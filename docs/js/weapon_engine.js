(function () {
  "use strict";

  const container = document.getElementById("canvas-container");
  const pinsLayer = document.getElementById("pins-layer");

  let grid = new THREE.GridHelper(10, 20, 0x7a9183, 0x9eb0a5);

  function applyStudioTheme(isLight) {
    scene.background = new THREE.Color(isLight ? 0xe3eae5 : 0x2c3832);
    scene.remove(grid);
    grid = isLight
      ? new THREE.GridHelper(10, 20, 0x7b9485, 0xc3d0c8)
      : new THREE.GridHelper(10, 20, 0x4e6b5b, 0x37483f);
    grid.position.y = -1.15;
    scene.add(grid);
  }

  const scene = new THREE.Scene();
  const initialIsLight = document.documentElement.getAttribute("data-theme") === "light";

  const camera = new THREE.PerspectiveCamera(
    42,
    container.clientWidth / Math.max(1, container.clientHeight),
    0.05,
    100
  );
  camera.position.set(2.8, 1.35, 3.3);

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: "high-performance" });
  } catch (_e) {
    renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: "default" });
  }
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
  renderer.setSize(Math.max(1, container.clientWidth), Math.max(1, container.clientHeight));
  renderer.outputEncoding = THREE.sRGBEncoding;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.12;
  renderer.domElement.addEventListener("webglcontextlost", function (e) {
    e.preventDefault();
  }, false);
  renderer.domElement.addEventListener("webglcontextrestored", function () {
    resizeViewer();
    renderer.render(scene, camera);
  }, false);
  container.insertBefore(renderer.domElement, pinsLayer);

  const controls = new THREE.OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.dampingFactor = 0.08;
  controls.minDistance = 0.8;
  controls.maxDistance = 12;
  controls.autoRotateSpeed = 2.0;

  // Ánh sáng studio cân bằng: giữ chi tiết kim loại tối màu mà không làm bợt màu gỗ
  const hemiLight = new THREE.HemisphereLight(0xf0f6f2, 0x26322b, 0.92);
  scene.add(hemiLight);

  const keyLight = new THREE.DirectionalLight(0xfffaf0, 1.35);
  keyLight.position.set(4, 6, 5);
  scene.add(keyLight);

  const rimLight = new THREE.DirectionalLight(0xfff0c8, 0.85);
  rimLight.position.set(-5, 3, -4);
  scene.add(rimLight);

  const fillLight = new THREE.DirectionalLight(0xd8ebe2, 0.55);
  fillLight.position.set(-2, -2, 4);
  scene.add(fillLight);

  applyStudioTheme(initialIsLight);

  let weaponRoot = null;
  let partEntries = []; // { id, name, group, basePos, explodeVec, pinEl, localAnchor }
  let selectedPartId = null;
  let showPins = true;
  let wireframeEnabled = false;
  let explodeFactor = 0;

  // Vật liệu PBR chuẩn quân sự (màu thép xanh đen & gỗ óc chó sơn bóng chuẩn AK-47)
  const MAT = {
    steelDark: new THREE.MeshStandardMaterial({ color: 0x1c2225, metalness: 0.78, roughness: 0.34 }),
    steelBright: new THREE.MeshStandardMaterial({ color: 0x707b82, metalness: 0.88, roughness: 0.22 }),
    wood: new THREE.MeshStandardMaterial({ color: 0x5c2c12, metalness: 0.06, roughness: 0.52 }),
    bakelite: new THREE.MeshStandardMaterial({ color: 0x7a2a10, metalness: 0.14, roughness: 0.42 }),
    olive: new THREE.MeshStandardMaterial({ color: 0x354726, metalness: 0.22, roughness: 0.62 }),
    brass: new THREE.MeshStandardMaterial({ color: 0xc99626, metalness: 0.85, roughness: 0.28 }),
    copper: new THREE.MeshStandardMaterial({ color: 0xb85b2c, metalness: 0.86, roughness: 0.26 }),
    tnt: new THREE.MeshStandardMaterial({ color: 0xcda83e, metalness: 0.05, roughness: 0.72 }),
    rubber: new THREE.MeshStandardMaterial({ color: 0x1a1d1f, metalness: 0.08, roughness: 0.88 }),
    canopyGlass: new THREE.MeshStandardMaterial({ color: 0xd4a93a, metalness: 0.72, roughness: 0.14, transparent: true, opacity: 0.78 }),
    jetMetal: new THREE.MeshStandardMaterial({ color: 0x6f7f8c, metalness: 0.62, roughness: 0.32 }),
    jetDark: new THREE.MeshStandardMaterial({ color: 0x2e3740, metalness: 0.72, roughness: 0.38 }),
    missileWhite: new THREE.MeshStandardMaterial({ color: 0xdbe2e8, metalness: 0.18, roughness: 0.42 }),
    redAccent: new THREE.MeshStandardMaterial({ color: 0xb91c1c, metalness: 0.2, roughness: 0.45 })
  };

  function makeExtruded(pts2d, depth, mat, bevel) {
    const s = new THREE.Shape();
    pts2d.forEach((p, idx) => {
      if (idx === 0) s.moveTo(p[0], p[1]);
      else s.lineTo(p[0], p[1]);
    });
    s.closePath();
    const g = new THREE.ExtrudeGeometry(s, {
      depth: depth,
      bevelEnabled: Boolean(bevel),
      bevelThickness: bevel ? 0.008 : 0,
      bevelSize: bevel ? 0.008 : 0,
      bevelSegments: bevel ? 2 : 1
    });
    g.translate(0, 0, -depth / 2);
    return new THREE.Mesh(g, mat);
  }

  function cloneMat(mat) {
    return mat.clone();
  }

  function addPart(root, id, name, group, explodeVec, anchorOffset) {
    group.userData.partId = id;
    group.userData.partName = name;
    group.traverse((obj) => {
      if (obj.isMesh) {
        obj.userData.partId = id;
        obj.userData.partName = name;
        obj.material = cloneMat(obj.material);
      }
    });
    root.add(group);

    const box = new THREE.Box3().setFromObject(group);
    const center = new THREE.Vector3();
    box.getCenter(center);
    if (anchorOffset) center.add(anchorOffset);

    partEntries.push({
      id: id,
      name: name,
      group: group,
      basePos: group.position.clone(),
      explodeVec: explodeVec,
      localAnchor: center.sub(group.position),
      pinEl: null
    });
  }

  function buildAK47() {
    const root = new THREE.Group();

    // 1. Nòng súng, bù giật vát, thông nòng & bộ phận ngắm chuẩn
    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.029, 0.035, 1.56, 22), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.06, 0.96);
    barrel.add(bTube);

    // Đầu bù giật vát AKM/AK-47
    const muzzle = new THREE.Mesh(new THREE.CylinderGeometry(0.036, 0.034, 0.11, 18), MAT.steelDark);
    muzzle.rotation.x = Math.PI / 2;
    muzzle.position.set(0, 0.06, 1.76);
    barrel.add(muzzle);

    // Thông nòng thép dưới nòng
    const cleanRod = new THREE.Mesh(new THREE.CylinderGeometry(0.008, 0.008, 1.15, 10), MAT.steelBright);
    cleanRod.rotation.x = Math.PI / 2;
    cleanRod.position.set(0, 0.015, 1.02);
    barrel.add(cleanRod);

    // Ống dẫn khí & khối trích khí nghiêng 45°
    const gasTube = new THREE.Mesh(new THREE.CylinderGeometry(0.024, 0.024, 0.68, 16), MAT.steelDark);
    gasTube.rotation.x = Math.PI / 2;
    gasTube.position.set(0, 0.135, 0.62);
    barrel.add(gasTube);

    const gasBlock = makeExtruded([[0.90, 0.04], [1.04, 0.04], [1.01, 0.16], [0.92, 0.16]], 0.056, MAT.steelDark, true);
    gasBlock.rotation.y = -Math.PI / 2;
    barrel.add(gasBlock);

    // Tai gắn lưỡi lê
    const bayoLug = new THREE.Mesh(new THREE.BoxGeometry(0.032, 0.05, 0.07), MAT.steelDark);
    bayoLug.position.set(0, 0.015, 1.02);
    barrel.add(bayoLug);

    // Đế đầu ngắm & vòng bảo vệ đầu ngắm (hooded front sight)
    const fsBase = makeExtruded([[1.48, 0.04], [1.62, 0.04], [1.59, 0.19], [1.51, 0.19]], 0.044, MAT.steelDark, true);
    fsBase.rotation.y = -Math.PI / 2;
    barrel.add(fsBase);
    const fsHood = new THREE.Mesh(new THREE.TorusGeometry(0.034, 0.007, 8, 18, Math.PI * 1.4), MAT.steelDark);
    fsHood.rotation.z = -Math.PI * 0.2;
    fsHood.position.set(0, 0.22, 1.55);
    barrel.add(fsHood);
    const fsPost = new THREE.Mesh(new THREE.CylinderGeometry(0.005, 0.005, 0.05, 8), MAT.steelBright);
    fsPost.position.set(0, 0.21, 1.55);
    barrel.add(fsPost);

    // Bệ thước ngắm sau
    const rearSightBase = new THREE.Mesh(new THREE.BoxGeometry(0.074, 0.075, 0.18), MAT.steelDark);
    rearSightBase.position.set(0, 0.135, 0.26);
    barrel.add(rearSightBase);
    const sightLeaf = new THREE.Mesh(new THREE.BoxGeometry(0.042, 0.018, 0.14), MAT.steelBright);
    sightLeaf.position.set(0, 0.175, 0.25);
    barrel.add(sightLeaf);
    addPart(root, "ak_barrel", "Nòng súng & Bộ phận ngắm", barrel, new THREE.Vector3(0, 0.25, 0.95));

    // 2. Hộp khóa nòng, búa đập nội bộ & tay nắm cong chuẩn
    const receiver = new THREE.Group();
    const recBox = makeExtruded([[-0.54, -0.07], [0.24, -0.07], [0.24, 0.09], [-0.54, 0.09]], 0.105, MAT.steelDark, true);
    recBox.rotation.y = -Math.PI / 2;
    receiver.add(recBox);

    // Búa đập (Hammer) bên trong hộp khóa nòng (nhìn thấy khi mở nắp / X-Ray)
    const hammer = new THREE.Mesh(new THREE.BoxGeometry(0.034, 0.10, 0.045), MAT.steelBright);
    hammer.position.set(0, 0.02, -0.22);
    hammer.rotation.x = 0.55;
    hammer.name = "ak_hammer";
    receiver.add(hammer);

    // Viên đạn mẫu 7,62×39mm trong buồng nạp
    const demoCase = new THREE.Mesh(new THREE.CylinderGeometry(0.012, 0.014, 0.085, 10), MAT.brass);
    demoCase.rotation.x = Math.PI / 2;
    demoCase.position.set(0, 0.042, 0.14);
    receiver.add(demoCase);
    const demoBullet = new THREE.Mesh(new THREE.ConeGeometry(0.012, 0.042, 10), MAT.copper);
    demoBullet.rotation.x = Math.PI / 2;
    demoBullet.position.set(0, 0.042, 0.203);
    receiver.add(demoBullet);

    // Gân tăng cứng & chốt đinh tán trên hộp khóa nòng
    const dimpleL = new THREE.Mesh(new THREE.BoxGeometry(0.012, 0.04, 0.09), MAT.steelBright);
    dimpleL.position.set(-0.058, 0.01, 0.04);
    receiver.add(dimpleL);
    const dimpleR = dimpleL.clone();
    dimpleR.position.x = 0.058;
    receiver.add(dimpleR);

    // Cần định cách bắn (Selector lever) — xoay theo chế độ An toàn / Liên thanh / Phát một
    const selector = new THREE.Mesh(new THREE.BoxGeometry(0.014, 0.032, 0.27), MAT.steelBright);
    selector.position.set(0.064, 0.03, -0.18);
    selector.rotation.x = 0.08;
    selector.name = "ak_selector";
    receiver.add(selector);
    const selPivot = new THREE.Mesh(new THREE.CylinderGeometry(0.018, 0.018, 0.02, 12), MAT.steelDark);
    selPivot.rotation.z = Math.PI / 2;
    selPivot.position.set(0.062, 0.018, -0.30);
    receiver.add(selPivot);

    // Tay nắm cong Bakelite
    const grip = makeExtruded([[-0.05, 0], [0.05, 0], [0.03, -0.29], [-0.07, -0.29]], 0.076, MAT.bakelite, true);
    grip.rotation.y = -Math.PI / 2;
    grip.position.set(0, -0.07, -0.31);
    receiver.add(grip);
    addPart(root, "ak_receiver", "Hộp khóa nòng & Tay nắm", receiver, new THREE.Vector3(0, 0, 0), new THREE.Vector3(0, -0.14, -0.34));

    // 3. Nắp hộp khóa nòng có gân dập
    const cover = new THREE.Group();
    const coverMesh = new THREE.Mesh(new THREE.CylinderGeometry(0.056, 0.056, 0.72, 18, 1, false, -Math.PI / 2, Math.PI), MAT.steelDark);
    coverMesh.rotation.x = Math.PI / 2;
    coverMesh.rotation.z = Math.PI / 2;
    coverMesh.position.set(0, 0.09, -0.16);
    cover.add(coverMesh);
    for (let i = -2; i <= 2; i++) {
      const rib = new THREE.Mesh(new THREE.TorusGeometry(0.057, 0.004, 6, 14, Math.PI), MAT.steelBright);
      rib.position.set(0, 0.09, -0.16 + i * 0.11);
      cover.add(rib);
    }
    const coverLatch = new THREE.Mesh(new THREE.BoxGeometry(0.038, 0.032, 0.04), MAT.steelBright);
    coverLatch.position.set(0, 0.085, -0.53);
    cover.add(coverLatch);
    addPart(root, "ak_cover", "Nắp hộp khóa nòng", cover, new THREE.Vector3(0, 0.85, -0.15));

    // 4. Bệ khóa nòng, tay kéo & thoi đẩy
    const bolt = new THREE.Group();
    const boltCarrier = new THREE.Mesh(new THREE.BoxGeometry(0.074, 0.074, 0.48), MAT.steelBright);
    boltCarrier.position.set(0, 0.055, -0.12);
    bolt.add(boltCarrier);
    const handleStem = new THREE.Mesh(new THREE.CylinderGeometry(0.013, 0.015, 0.09, 10), MAT.steelBright);
    handleStem.rotation.z = Math.PI / 2;
    handleStem.position.set(0.072, 0.055, 0.02);
    bolt.add(handleStem);
    const handleKnob = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.016, 0.045, 12), MAT.steelBright);
    handleKnob.rotation.z = Math.PI / 2;
    handleKnob.position.set(0.115, 0.055, 0.02);
    bolt.add(handleKnob);
    const piston = new THREE.Mesh(new THREE.CylinderGeometry(0.016, 0.016, 0.46, 12), MAT.steelBright);
    piston.rotation.x = Math.PI / 2;
    piston.position.set(0, 0.105, 0.34);
    bolt.add(piston);
    const recoilGuide = new THREE.Mesh(new THREE.CylinderGeometry(0.012, 0.012, 0.38, 10), MAT.brass);
    recoilGuide.rotation.x = Math.PI / 2;
    recoilGuide.position.set(0, 0.082, -0.34);
    bolt.add(recoilGuide);
    // Các vòng lò xo đẩy về (nhìn rõ & nén giãn khi bắn lúc Mở nắp / X-Ray)
    const springGrp = new THREE.Group();
    springGrp.position.set(0, 0.082, -0.52);
    springGrp.name = "ak_spring_group";
    for (let s = 0; s < 10; s++) {
      const coil = new THREE.Mesh(new THREE.TorusGeometry(0.021, 0.0045, 6, 12), MAT.steelBright);
      coil.position.set(0, 0, 0.02 + s * 0.034);
      springGrp.add(coil);
    }
    bolt.add(springGrp);
    addPart(root, "ak_bolt", "Bệ khóa nòng & Bộ phận đẩy về", bolt, new THREE.Vector3(0.45, 0.48, -0.75));

    // 5. Ốp lót tay gỗ bo tròn
    const handguard = new THREE.Group();
    const lowerHg = makeExtruded([[0.25, -0.02], [0.81, -0.01], [0.81, 0.06], [0.25, 0.07]], 0.11, MAT.wood, true);
    lowerHg.rotation.y = -Math.PI / 2;
    handguard.add(lowerHg);
    const upperHg = new THREE.Mesh(new THREE.CylinderGeometry(0.048, 0.048, 0.46, 16, 1, false, -Math.PI / 2, Math.PI), MAT.wood);
    upperHg.rotation.x = Math.PI / 2;
    upperHg.rotation.z = Math.PI / 2;
    upperHg.position.set(0, 0.125, 0.54);
    handguard.add(upperHg);
    const hgCap = new THREE.Mesh(new THREE.BoxGeometry(0.114, 0.15, 0.025), MAT.steelDark);
    hgCap.position.set(0, 0.055, 0.81);
    handguard.add(hgCap);
    addPart(root, "ak_handguard", "Ốp lót tay & Ống dẫn thoi", handguard, new THREE.Vector3(0, 0.55, 0.45));

    // 6. Báng súng gỗ dáng cong đặc trưng AK-47
    const stock = new THREE.Group();
    const stockBody = makeExtruded([
      [-0.53, 0.06], [-0.53, -0.07],
      [-0.95, -0.15], [-1.31, -0.25],
      [-1.31, 0.00], [-0.95, 0.03]
    ], 0.088, MAT.wood, true);
    stockBody.rotation.y = -Math.PI / 2;
    stock.add(stockBody);
    const buttPlate = new THREE.Mesh(new THREE.BoxGeometry(0.095, 0.255, 0.028), MAT.steelDark);
    buttPlate.position.set(0, -0.125, -1.32);
    stock.add(buttPlate);
    const swivel = new THREE.Mesh(new THREE.TorusGeometry(0.022, 0.006, 8, 14), MAT.steelBright);
    swivel.rotation.y = Math.PI / 2;
    swivel.position.set(-0.055, -0.06, -0.78);
    stock.add(swivel);
    addPart(root, "ak_stock", "Báng súng", stock, new THREE.Vector3(0, -0.05, -0.95));

    // 7. Hộp tiếp đạn cong đặc trưng 30 viên có gân nổi
    const mag = new THREE.Group();
    const segs = 7;
    for (let i = 0; i < segs; i++) {
      const t = i / (segs - 1);
      const seg = new THREE.Mesh(new THREE.BoxGeometry(0.072, 0.098, 0.165), MAT.bakelite);
      seg.position.set(0, -0.11 - i * 0.082, 0.09 + Math.pow(t, 1.55) * 0.21);
      seg.rotation.x = -0.08 - t * 0.50;
      mag.add(seg);
      if (i > 0 && i < segs - 1) {
        const rib = new THREE.Mesh(new THREE.BoxGeometry(0.080, 0.016, 0.14), MAT.bakelite);
        rib.position.copy(seg.position);
        rib.rotation.copy(seg.rotation);
        mag.add(rib);
      }
    }
    const magBase = new THREE.Mesh(new THREE.BoxGeometry(0.082, 0.028, 0.18), MAT.steelDark);
    magBase.position.set(0, -0.635, 0.315);
    magBase.rotation.x = -0.58;
    mag.add(magBase);
    addPart(root, "ak_magazine", "Hộp tiếp đạn cong (30 viên)", mag, new THREE.Vector3(0, -0.95, 0.20));

    // 8. Bộ phận cò & Vòng bảo vệ
    const trigger = new THREE.Group();
    const guard = new THREE.Mesh(new THREE.TorusGeometry(0.068, 0.011, 8, 20, Math.PI), MAT.steelDark);
    guard.rotation.y = Math.PI / 2;
    guard.rotation.z = Math.PI;
    guard.position.set(0, -0.07, -0.18);
    trigger.add(guard);
    const trigBlade = new THREE.Mesh(new THREE.BoxGeometry(0.016, 0.082, 0.024), MAT.steelBright);
    trigBlade.position.set(0, -0.085, -0.175);
    trigBlade.rotation.x = 0.28;
    trigBlade.name = "ak_trig_blade";
    trigger.add(trigBlade);
    const magCatch = new THREE.Mesh(new THREE.BoxGeometry(0.036, 0.062, 0.02), MAT.steelDark);
    magCatch.position.set(0, -0.095, -0.03);
    magCatch.rotation.x = -0.15;
    trigger.add(magCatch);
    addPart(root, "ak_trigger", "Bộ phận cò & Vòng bảo vệ", trigger, new THREE.Vector3(0, -0.55, -0.15), new THREE.Vector3(0, -0.08, 0.04));

    return root;
  }

  function buildK54() {
    const root = new THREE.Group();

    // 1. Thân súng & Tay nắm
    const frame = new THREE.Group();
    const lower = new THREE.Mesh(new THREE.BoxGeometry(0.11, 0.11, 0.92), MAT.steelDark);
    lower.position.set(0, 0.02, 0.12);
    frame.add(lower);
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.115, 0.56, 0.25), MAT.steelDark);
    grip.position.set(0, -0.27, -0.26);
    grip.rotation.x = 0.22;
    frame.add(grip);
    const panel = new THREE.Mesh(new THREE.BoxGeometry(0.128, 0.44, 0.18), MAT.bakelite);
    panel.position.set(0, -0.27, -0.26);
    panel.rotation.x = 0.22;
    frame.add(panel);
    addPart(root, "k54_frame", "Thân súng & Tay nắm", frame, new THREE.Vector3(0, 0, 0));

    // 2. Khối khóa nòng (Thanh trượt) bo tròn & khía rãnh chống trượt
    const slide = new THREE.Group();
    const slideBody = makeExtruded([[-0.42, 0.08], [0.58, 0.08], [0.58, 0.20], [-0.42, 0.20]], 0.116, MAT.steelBright, true);
    slideBody.rotation.y = -Math.PI / 2;
    slide.add(slideBody);
    const slideTop = new THREE.Mesh(new THREE.CylinderGeometry(0.059, 0.059, 1.0, 16, 1, false, -Math.PI / 2, Math.PI), MAT.steelBright);
    slideTop.rotation.x = Math.PI / 2;
    slideTop.rotation.z = Math.PI / 2;
    slideTop.position.set(0, 0.19, 0.08);
    slide.add(slideTop);
    for (let s = 0; s < 7; s++) {
      const serL = new THREE.Mesh(new THREE.BoxGeometry(0.008, 0.09, 0.012), MAT.steelDark);
      serL.position.set(-0.062, 0.145, -0.35 + s * 0.026);
      slide.add(serL);
      const serR = serL.clone();
      serR.position.x = 0.062;
      slide.add(serR);
    }
    const rearSight = new THREE.Mesh(new THREE.BoxGeometry(0.072, 0.042, 0.05), MAT.steelDark);
    rearSight.position.set(0, 0.245, -0.36);
    slide.add(rearSight);
    const frontSight = new THREE.Mesh(new THREE.BoxGeometry(0.024, 0.046, 0.045), MAT.steelDark);
    frontSight.position.set(0, 0.245, 0.53);
    slide.add(frontSight);
    addPart(root, "k54_slide", "Khối khóa nòng (Thanh trượt)", slide, new THREE.Vector3(0, 0.55, -0.65));

    // 3. Nòng súng
    const barrel = new THREE.Group();
    const tube = new THREE.Mesh(new THREE.CylinderGeometry(0.036, 0.038, 0.88, 20), MAT.steelBright);
    tube.rotation.x = Math.PI / 2;
    tube.position.set(0, 0.13, 0.18);
    barrel.add(tube);
    addPart(root, "k54_barrel", "Nòng súng", barrel, new THREE.Vector3(0, 0.20, 0.85));

    // 4. Lò xo đẩy về
    const spring = new THREE.Group();
    const rod = new THREE.Mesh(new THREE.CylinderGeometry(0.018, 0.018, 0.62, 12), MAT.steelDark);
    rod.rotation.x = Math.PI / 2;
    rod.position.set(0, 0.05, 0.24);
    spring.add(rod);
    addPart(root, "k54_spring", "Lò xo đẩy về & Cốt lò xo", spring, new THREE.Vector3(0, -0.25, 0.75));

    // 5. Hộp tiếp đạn
    const mag = new THREE.Group();
    const magBox = new THREE.Mesh(new THREE.BoxGeometry(0.085, 0.52, 0.18), MAT.steelBright);
    magBox.position.set(0, -0.32, -0.27);
    magBox.rotation.x = 0.22;
    mag.add(magBox);
    const magBase = new THREE.Mesh(new THREE.BoxGeometry(0.10, 0.04, 0.21), MAT.steelDark);
    magBase.position.set(0, -0.58, -0.33);
    magBase.rotation.x = 0.22;
    mag.add(magBase);
    addPart(root, "k54_magazine", "Hộp tiếp đạn (8 viên)", mag, new THREE.Vector3(0, -0.95, -0.22));

    // 6. Cò súng & Búa đập
    const trig = new THREE.Group();
    const guard = new THREE.Mesh(new THREE.TorusGeometry(0.08, 0.015, 8, 18, Math.PI), MAT.steelDark);
    guard.rotation.y = Math.PI / 2;
    guard.rotation.z = Math.PI;
    guard.position.set(0, -0.04, 0.02);
    trig.add(guard);
    const blade = new THREE.Mesh(new THREE.BoxGeometry(0.02, 0.09, 0.03), MAT.steelBright);
    blade.position.set(0, -0.06, 0.02);
    blade.rotation.x = 0.2;
    trig.add(blade);
    const hammer = new THREE.Mesh(new THREE.BoxGeometry(0.035, 0.10, 0.06), MAT.steelBright);
    hammer.position.set(0, 0.10, -0.45);
    hammer.rotation.x = -0.35;
    trig.add(hammer);
    addPart(root, "k54_trigger", "Cò súng & Búa đập", trig, new THREE.Vector3(0, -0.45, 0.15));

    return root;
  }

  function buildF1() {
    const root = new THREE.Group();

    // 1. Vỏ gang khía múi quả na đặc trưng F1
    const body = new THREE.Group();
    const shell = new THREE.Mesh(new THREE.SphereGeometry(0.45, 18, 12), MAT.olive);
    shell.scale.set(0.86, 1.18, 0.86);
    shell.position.set(0, -0.1, 0);
    body.add(shell);
    // Rãnh khía múi dọc & ngang
    for (let i = 0; i < 8; i++) {
      const a = (i / 8) * Math.PI * 2;
      const rib = new THREE.Mesh(new THREE.TorusGeometry(0.415, 0.028, 8, 22), MAT.olive);
      rib.scale.set(0.92, 1.24, 0.92);
      rib.rotation.y = a;
      rib.position.set(0, -0.1, 0);
      body.add(rib);
    }
    for (let j = -1; j <= 1; j++) {
      const ring = new THREE.Mesh(new THREE.TorusGeometry(0.39 - Math.abs(j) * 0.055, 0.026, 8, 24), MAT.olive);
      ring.rotation.x = Math.PI / 2;
      ring.position.set(0, -0.1 + j * 0.22, 0);
      body.add(ring);
    }
    const neck = new THREE.Mesh(new THREE.CylinderGeometry(0.16, 0.19, 0.18, 18), MAT.olive);
    neck.position.set(0, 0.42, 0);
    body.add(neck);
    addPart(root, "f1_body", "Vỏ gang khía múi", body, new THREE.Vector3(-0.75, -0.15, 0));

    // 2. Lõi thuốc nổ TNT bên trong
    const charge = new THREE.Group();
    const tntMesh = new THREE.Mesh(new THREE.SphereGeometry(0.32, 16, 12), MAT.tnt);
    tntMesh.scale.set(0.84, 1.12, 0.84);
    tntMesh.position.set(0, -0.1, 0);
    charge.add(tntMesh);
    addPart(root, "f1_charge", "Thuốc nổ TNT bên trong", charge, new THREE.Vector3(0, -0.15, 0));

    // 3. Kíp nổ
    const det = new THREE.Group();
    const detTube = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.045, 0.45, 16), MAT.brass);
    detTube.position.set(0, 0.15, 0);
    det.add(detTube);
    addPart(root, "f1_detonator", "Kíp nổ & Hạt lửa", det, new THREE.Vector3(0, 0.55, 0));

    // 4. Bộ phận gây nổ (Ngòi nổ)
    const fuze = new THREE.Group();
    const fuzeCap = new THREE.Mesh(new THREE.CylinderGeometry(0.14, 0.16, 0.26, 18), MAT.steelBright);
    fuzeCap.position.set(0, 0.62, 0);
    fuze.add(fuzeCap);
    addPart(root, "f1_fuze", "Bộ phận gây nổ (Ngòi nổ)", fuze, new THREE.Vector3(0, 0.95, 0));

    // 5. Cần bẩy (Mỏ vịt)
    const lever = new THREE.Group();
    const topArm = new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.04, 0.34), MAT.olive);
    topArm.position.set(0.14, 0.75, 0);
    lever.add(topArm);
    const sideArm = new THREE.Mesh(new THREE.BoxGeometry(0.04, 0.72, 0.14), MAT.olive);
    sideArm.position.set(0.42, 0.36, 0);
    sideArm.rotation.z = 0.14;
    lever.add(sideArm);
    addPart(root, "f1_lever", "Cần bẩy an toàn (Mỏ vịt)", lever, new THREE.Vector3(0.85, 0.65, 0));

    // 6. Chốt an toàn & Vòng kéo
    const pin = new THREE.Group();
    const ring = new THREE.Mesh(new THREE.TorusGeometry(0.13, 0.02, 10, 24), MAT.steelBright);
    ring.position.set(-0.26, 0.68, 0);
    pin.add(ring);
    const pinRod = new THREE.Mesh(new THREE.CylinderGeometry(0.015, 0.015, 0.24, 10), MAT.steelBright);
    pinRod.rotation.z = Math.PI / 2;
    pinRod.position.set(-0.08, 0.68, 0);
    pin.add(pinRod);
    addPart(root, "f1_pin", "Chốt an toàn & Vòng kéo", pin, new THREE.Vector3(-0.75, 0.85, 0));

    return root;
  }

  function buildB41() {
    const root = new THREE.Group();

    // 1. Thân ống phóng & Loa phụt
    const tube = new THREE.Group();
    const mainTube = new THREE.Mesh(new THREE.CylinderGeometry(0.075, 0.075, 2.0, 22), MAT.olive);
    mainTube.rotation.x = Math.PI / 2;
    mainTube.position.set(0, 0.05, 0);
    tube.add(mainTube);

    const chamber = new THREE.Mesh(new THREE.CylinderGeometry(0.105, 0.105, 0.55, 22), MAT.olive);
    chamber.rotation.x = Math.PI / 2;
    chamber.position.set(0, 0.05, -0.35);
    tube.add(chamber);

    const nozzle = new THREE.Mesh(new THREE.CylinderGeometry(0.075, 0.13, 0.34, 22, 1, true), MAT.steelDark);
    nozzle.rotation.x = Math.PI / 2;
    nozzle.position.set(0, 0.05, -1.16);
    tube.add(nozzle);
    addPart(root, "b41_tube", "Thân ống phóng & Loa phụt", tube, new THREE.Vector3(0, 0, 0));

    // 2. Ốp gỗ cách nhiệt
    const wood = new THREE.Group();
    const shield = new THREE.Mesh(new THREE.CylinderGeometry(0.095, 0.095, 0.68, 20), MAT.wood);
    shield.rotation.x = Math.PI / 2;
    shield.position.set(0, 0.05, -0.32);
    wood.add(shield);
    addPart(root, "b41_wood", "Ốp gỗ cách nhiệt", wood, new THREE.Vector3(0, 0.62, -0.25));

    // 3. Tay nắm & Cò súng
    const grip = new THREE.Group();
    const frontGrip = new THREE.Mesh(new THREE.BoxGeometry(0.07, 0.28, 0.10), MAT.bakelite);
    frontGrip.position.set(0, -0.15, 0.55);
    frontGrip.rotation.x = 0.15;
    grip.add(frontGrip);
    const rearGrip = new THREE.Mesh(new THREE.BoxGeometry(0.07, 0.25, 0.09), MAT.bakelite);
    rearGrip.position.set(0, -0.14, 0.12);
    grip.add(rearGrip);
    addPart(root, "b41_grip", "Tay nắm & Bộ phận cò", grip, new THREE.Vector3(0, -0.75, 0.2));

    // 4. Kính ngắm quang học PGO-7 có bầu thị kính & núm chỉnh
    const sight = new THREE.Group();
    const scope = new THREE.Mesh(new THREE.CylinderGeometry(0.056, 0.048, 0.38, 18), MAT.steelDark);
    scope.rotation.x = Math.PI / 2;
    scope.position.set(-0.14, 0.16, 0.22);
    sight.add(scope);
    const eyecup = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.054, 0.10, 16), MAT.rubber);
    eyecup.rotation.x = Math.PI / 2;
    eyecup.position.set(-0.14, 0.16, -0.02);
    sight.add(eyecup);
    const lens = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.042, 0.015, 16), MAT.canopyGlass);
    lens.rotation.x = Math.PI / 2;
    lens.position.set(-0.14, 0.16, 0.41);
    sight.add(lens);
    const mount = new THREE.Mesh(new THREE.BoxGeometry(0.11, 0.09, 0.11), MAT.steelDark);
    mount.position.set(-0.08, 0.11, 0.22);
    sight.add(mount);
    addPart(root, "b41_sight", "Kính ngắm quang học PGO-7", sight, new THREE.Vector3(-0.85, 0.55, 0.15));

    // 5. Đầu đạn lõm xuyên giáp PG-7 dáng chuẩn LatheGeometry
    const warhead = new THREE.Group();
    const pg7Pts = [
      new THREE.Vector2(0.004, 0.0),
      new THREE.Vector2(0.026, 0.0),
      new THREE.Vector2(0.028, 0.16),
      new THREE.Vector2(0.095, 0.34),
      new THREE.Vector2(0.165, 0.46),
      new THREE.Vector2(0.168, 0.54),
      new THREE.Vector2(0.075, 0.72),
      new THREE.Vector2(0.052, 0.76)
    ];
    const pg7Mesh = new THREE.Mesh(new THREE.LatheGeometry(pg7Pts, 24), MAT.olive);
    pg7Mesh.rotation.x = -Math.PI / 2;
    pg7Mesh.position.set(0, 0.05, 1.76);
    warhead.add(pg7Mesh);
    const fuseTip = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.032, 0.11, 14), MAT.steelBright);
    fuseTip.rotation.x = Math.PI / 2;
    fuseTip.position.set(0, 0.05, 1.78);
    warhead.add(fuseTip);
    const warRing = new THREE.Mesh(new THREE.TorusGeometry(0.168, 0.012, 8, 22), MAT.redAccent);
    warRing.position.set(0, 0.05, 1.26);
    warhead.add(warRing);
    addPart(root, "b41_warhead", "Đầu đạn lõm xuyên giáp PG-7", warhead, new THREE.Vector3(0, 0, 1.35));

    // 6. Ống liều phóng & 4 cánh ổn định
    const booster = new THREE.Group();
    const tail = new THREE.Mesh(new THREE.CylinderGeometry(0.052, 0.052, 0.55, 16), MAT.brass);
    tail.rotation.x = Math.PI / 2;
    tail.position.set(0, 0.05, 0.78);
    booster.add(tail);
    for (let i = 0; i < 4; i++) {
      const fin = new THREE.Mesh(new THREE.BoxGeometry(0.012, 0.11, 0.18), MAT.steelBright);
      fin.rotation.z = (i * Math.PI) / 2;
      fin.position.set(0, 0.05, 0.56);
      booster.add(fin);
    }
    addPart(root, "b41_booster", "Ống liều phóng & Cánh ổn định", booster, new THREE.Vector3(0, 0, 0.72));

    return root;
  }

  function buildSTV215() {
    const root = new THREE.Group();

    // 1. Nòng súng & Loa che lửa đầu nòng
    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.030, 0.034, 1.08, 20), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.06, 0.72);
    barrel.add(bTube);
    const flash = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.036, 0.14, 16), MAT.steelDark);
    flash.rotation.x = Math.PI / 2;
    flash.position.set(0, 0.06, 1.30);
    barrel.add(flash);
    const frontSight = new THREE.Mesh(new THREE.BoxGeometry(0.04, 0.12, 0.06), MAT.steelDark);
    frontSight.position.set(0, 0.12, 1.15);
    barrel.add(frontSight);
    addPart(root, "stv_barrel", "Nòng súng & Loa che lửa", barrel, new THREE.Vector3(0, 0.22, 0.90));

    // 2. Thân súng, Tay nắm & Cần chọn chế độ bắn
    const receiver = new THREE.Group();
    const recBox = new THREE.Mesh(new THREE.BoxGeometry(0.115, 0.165, 0.78), MAT.steelDark);
    recBox.position.set(0, 0.01, -0.14);
    receiver.add(recBox);
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.088, 0.31, 0.115), MAT.olive);
    grip.position.set(0, -0.20, -0.33);
    grip.rotation.x = 0.26;
    receiver.add(grip);
    addPart(root, "stv_receiver", "Thân súng & Tay nắm polymer", receiver, new THREE.Vector3(0, 0, 0));

    // 3. Nắp hộp khóa nòng & Ray Picatinny
    const cover = new THREE.Group();
    const coverMesh = new THREE.Mesh(new THREE.BoxGeometry(0.105, 0.075, 0.72), MAT.steelDark);
    coverMesh.position.set(0, 0.12, -0.15);
    cover.add(coverMesh);
    const rail = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.025, 0.64), MAT.steelBright);
    rail.position.set(0, 0.168, -0.15);
    cover.add(rail);
    addPart(root, "stv_cover", "Nắp hộp khóa nòng & Ray Picatinny", cover, new THREE.Vector3(0, 0.85, -0.15));

    // 4. Bệ khóa nòng & Bộ phận đẩy về
    const bolt = new THREE.Group();
    const boltCarrier = new THREE.Mesh(new THREE.BoxGeometry(0.075, 0.075, 0.46), MAT.steelBright);
    boltCarrier.position.set(0, 0.055, -0.12);
    bolt.add(boltCarrier);
    const handle = new THREE.Mesh(new THREE.CylinderGeometry(0.014, 0.014, 0.09, 10), MAT.steelBright);
    handle.rotation.z = Math.PI / 2;
    handle.position.set(-0.075, 0.065, 0.04);
    bolt.add(handle);
    addPart(root, "stv_bolt", "Bệ khóa nòng & Tay kéo bệ khóa nòng", bolt, new THREE.Vector3(-0.45, 0.48, -0.75));

    // 5. Ốp lót tay polymer
    const handguard = new THREE.Group();
    const hg = new THREE.Mesh(new THREE.BoxGeometry(0.125, 0.145, 0.54), MAT.olive);
    hg.position.set(0, 0.05, 0.52);
    handguard.add(hg);
    addPart(root, "stv_handguard", "Ốp lót tay polymer & Ray phụ kiện", handguard, new THREE.Vector3(0, 0.55, 0.45));

    // 6. Báng gập polymer
    const stock = new THREE.Group();
    const stockBar = new THREE.Mesh(new THREE.BoxGeometry(0.065, 0.16, 0.72), MAT.olive);
    stockBar.position.set(0, -0.02, -0.88);
    stock.add(stockBar);
    const butt = new THREE.Mesh(new THREE.BoxGeometry(0.085, 0.24, 0.05), MAT.steelDark);
    butt.position.set(0, -0.05, -1.24);
    stock.add(butt);
    addPart(root, "stv_stock", "Báng gập polymer", stock, new THREE.Vector3(0, -0.05, -0.95));

    // 7. Hộp tiếp đạn cong (30 viên)
    const mag = new THREE.Group();
    for (let i = 0; i < 6; i++) {
      const seg = new THREE.Mesh(new THREE.BoxGeometry(0.076, 0.11, 0.16), MAT.steelDark);
      const t = i / 5;
      seg.position.set(0, -0.13 - i * 0.095, 0.10 + Math.pow(t, 1.5) * 0.18);
      seg.rotation.x = -0.12 - t * 0.45;
      mag.add(seg);
    }
    addPart(root, "stv_magazine", "Hộp tiếp đạn cong (30 viên)", mag, new THREE.Vector3(0, -0.95, 0.20));

    return root;
  }

  function disposeObject3D(obj) {
    if (!obj) return;
    obj.traverse((child) => {
      if (child.geometry) {
        child.geometry.dispose();
      }
      if (child.material) {
        const mats = Array.isArray(child.material) ? child.material : [child.material];
        mats.forEach((m) => {
          ["map", "normalMap", "roughnessMap", "metalnessMap", "emissiveMap", "aoMap", "alphaMap"].forEach((key) => {
            if (m[key]) {
              m[key].dispose();
            }
          });
          m.dispose();
        });
      }
    });
  }

  function clearCurrentWeapon() {
    if (typeof resetSimEffects === "function") resetSimEffects();
    if (weaponRoot) {
      scene.remove(weaponRoot);
      disposeObject3D(weaponRoot);
      weaponRoot = null;
    }
    if (renderer && renderer.renderLists) {
      renderer.renderLists.dispose();
    }
    partEntries.forEach((p) => {
      if (p.pinEl && p.pinEl.parentNode) p.pinEl.parentNode.removeChild(p.pinEl);
    });
    partEntries = [];
    selectedPartId = null;
    explodeFactor = 0;
  }

  function createPins() {
    partEntries.forEach((entry, idx) => {
      const pin = document.createElement("div");
      pin.className = "pin";
      pin.textContent = String(idx + 1);
      pin.addEventListener("click", (e) => {
        e.stopPropagation();
        selectPartById(entry.id, true);
      });
      pinsLayer.appendChild(pin);
      entry.pinEl = pin;
    });
  }

  function updatePins() {
    if (!showPins || !weaponRoot) {
      pinsLayer.style.display = "none";
      return;
    }
    pinsLayer.style.display = "block";
    const width = container.clientWidth;
    const height = container.clientHeight;
    const tempV = new THREE.Vector3();

    partEntries.forEach((entry) => {
      if (!entry.pinEl) return;
      tempV.copy(entry.localAnchor).add(entry.group.position);
      tempV.applyMatrix4(weaponRoot.matrixWorld);
      tempV.project(camera);
      if (tempV.z > 1) {
        entry.pinEl.style.display = "none";
      } else {
        entry.pinEl.style.display = "flex";
        entry.pinEl.style.left = `${(tempV.x * 0.5 + 0.5) * width}px`;
        entry.pinEl.style.top = `${(-tempV.y * 0.5 + 0.5) * height}px`;
      }
      entry.pinEl.classList.toggle("active", entry.id === selectedPartId);
    });
  }

  function applyHighlight() {
    partEntries.forEach((entry) => {
      const isSelected = entry.id === selectedPartId;
      entry.group.traverse((obj) => {
        if (obj.isMesh && obj.material) {
          obj.material.emissive = new THREE.Color(isSelected ? 0xfbc02d : 0x000000);
          obj.material.emissiveIntensity = isSelected ? 0.45 : 0.0;
          obj.material.wireframe = wireframeEnabled;
        }
      });
    });
  }

  function selectPartById(partId, notifyAndroid) {
    selectedPartId = partId;
    applyHighlight();
    const found = partEntries.find((p) => p.id === partId);
    if (notifyAndroid && found && window.AndroidBridge && window.AndroidBridge.onPartSelected) {
      window.AndroidBridge.onPartSelected(found.id, found.name);
    }
  }

  function buildCKC() {
    const root = new THREE.Group();

    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.028, 0.032, 1.55, 18), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.05, 0.85);
    barrel.add(bTube);
    const bayonet = new THREE.Mesh(new THREE.BoxGeometry(0.014, 0.04, 0.58), MAT.steelBright);
    bayonet.position.set(0, -0.02, 1.25);
    barrel.add(bayonet);
    addPart(root, "ckc_barrel", "Nòng súng & Lê gập", barrel, new THREE.Vector3(0, 0.25, 0.95));

    const stock = new THREE.Group();
    const fullStock = new THREE.Mesh(new THREE.BoxGeometry(0.095, 0.16, 1.85), MAT.wood);
    fullStock.position.set(0, -0.04, -0.15);
    stock.add(fullStock);
    const butt = new THREE.Mesh(new THREE.BoxGeometry(0.098, 0.24, 0.55), MAT.wood);
    butt.position.set(0, -0.09, -0.95);
    butt.rotation.x = -0.12;
    stock.add(butt);
    addPart(root, "ckc_stock", "Thân gỗ & Báng súng", stock, new THREE.Vector3(0, -0.35, -0.45));

    const receiver = new THREE.Group();
    const recBox = new THREE.Mesh(new THREE.BoxGeometry(0.105, 0.14, 0.72), MAT.steelDark);
    recBox.position.set(0, 0.05, -0.12);
    receiver.add(recBox);
    addPart(root, "ckc_receiver", "Hộp khóa nòng", receiver, new THREE.Vector3(0, 0, 0));

    const bolt = new THREE.Group();
    const boltBody = new THREE.Mesh(new THREE.BoxGeometry(0.075, 0.06, 0.42), MAT.steelBright);
    boltBody.position.set(0, 0.11, -0.10);
    bolt.add(boltBody);
    addPart(root, "ckc_bolt", "Khóa nòng & Bệ khóa nòng", bolt, new THREE.Vector3(0.45, 0.55, -0.45));

    const mag = new THREE.Group();
    const magBox = new THREE.Mesh(new THREE.BoxGeometry(0.075, 0.18, 0.26), MAT.steelDark);
    magBox.position.set(0, -0.14, 0.08);
    mag.add(magBox);
    addPart(root, "ckc_magazine", "Hộp tiếp đạn liền (10 viên)", mag, new THREE.Vector3(0, -0.85, 0.15));

    return root;
  }

  function buildRPK() {
    const root = new THREE.Group();

    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.032, 0.038, 1.85, 20), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.06, 1.05);
    barrel.add(bTube);
    const gas = new THREE.Mesh(new THREE.CylinderGeometry(0.024, 0.024, 0.76, 16), MAT.steelDark);
    gas.rotation.x = Math.PI / 2;
    gas.position.set(0, 0.135, 0.65);
    barrel.add(gas);
    addPart(root, "rpk_barrel", "Nòng súng dài & Khối trích khí", barrel, new THREE.Vector3(0, 0.25, 0.95));

    const bipod = new THREE.Group();
    const legL = new THREE.Mesh(new THREE.CylinderGeometry(0.015, 0.015, 0.52, 10), MAT.steelDark);
    legL.position.set(-0.14, -0.18, 1.65);
    legL.rotation.z = 0.28;
    bipod.add(legL);
    const legR = new THREE.Mesh(new THREE.CylinderGeometry(0.015, 0.015, 0.52, 10), MAT.steelDark);
    legR.position.set(0.14, -0.18, 1.65);
    legR.rotation.z = -0.28;
    bipod.add(legR);
    addPart(root, "rpk_bipod", "Chân súng hai càng", bipod, new THREE.Vector3(0, -0.65, 0.75));

    const receiver = new THREE.Group();
    const recBox = new THREE.Mesh(new THREE.BoxGeometry(0.115, 0.165, 0.78), MAT.steelDark);
    recBox.position.set(0, 0.01, -0.15);
    receiver.add(recBox);
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.085, 0.30, 0.11), MAT.bakelite);
    grip.position.set(0, -0.20, -0.34);
    grip.rotation.x = 0.28;
    receiver.add(grip);
    addPart(root, "rpk_receiver", "Hộp khóa nòng & Tay nắm", receiver, new THREE.Vector3(0, 0, 0));

    const cover = new THREE.Group();
    const coverMesh = new THREE.Mesh(new THREE.BoxGeometry(0.105, 0.06, 0.72), MAT.steelDark);
    coverMesh.position.set(0, 0.11, -0.16);
    cover.add(coverMesh);
    addPart(root, "rpk_cover", "Nắp hộp khóa nòng & Thước ngắm", cover, new THREE.Vector3(0, 0.85, -0.15));

    const stock = new THREE.Group();
    const st = new THREE.Mesh(new THREE.BoxGeometry(0.095, 0.24, 0.78), MAT.wood);
    st.position.set(0, -0.06, -0.92);
    stock.add(st);
    addPart(root, "rpk_stock", "Báng súng lớn", stock, new THREE.Vector3(0, -0.05, -0.95));

    const mag = new THREE.Group();
    for (let i = 0; i < 7; i++) {
      const seg = new THREE.Mesh(new THREE.BoxGeometry(0.075, 0.11, 0.16), MAT.bakelite);
      const t = i / 6;
      seg.position.set(0, -0.14 - i * 0.105, 0.10 + Math.pow(t, 1.5) * 0.22);
      seg.rotation.x = -0.12 - t * 0.48;
      mag.add(seg);
    }
    addPart(root, "rpk_magazine", "Hộp tiếp đạn 40 viên (hoặc trống 75 viên)", mag, new THREE.Vector3(0, -0.95, 0.20));

    return root;
  }

  function buildK57() {
    const root = new THREE.Group();

    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.048, 1.55, 20), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.22, 0.65);
    barrel.add(bTube);
    addPart(root, "k57_barrel", "Nòng súng có cánh tản nhiệt", barrel, new THREE.Vector3(0, 0.45, 0.85));

    const receiver = new THREE.Group();
    const rec = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.22, 0.92), MAT.steelDark);
    rec.position.set(0, 0.20, -0.25);
    receiver.add(rec);
    const grips = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.16, 0.14), MAT.wood);
    grips.position.set(0, 0.18, -0.78);
    receiver.add(grips);
    addPart(root, "k57_receiver", "Hộp khóa nòng & Tay nắm sau", receiver, new THREE.Vector3(0, 0.35, -0.35));

    const shield = new THREE.Group();
    const plate = new THREE.Mesh(new THREE.BoxGeometry(0.86, 0.68, 0.03), MAT.olive);
    plate.position.set(0, 0.25, 0.15);
    plate.rotation.x = -0.15;
    shield.add(plate);
    addPart(root, "k57_shield", "Lá chắn thép bảo vệ", shield, new THREE.Vector3(0, 0.75, 0.35));

    const wheels = new THREE.Group();
    const axle = new THREE.Mesh(new THREE.CylinderGeometry(0.03, 0.03, 1.05, 14), MAT.olive);
    axle.rotation.z = Math.PI / 2;
    axle.position.set(0, -0.25, 0.05);
    wheels.add(axle);
    const wL = new THREE.Mesh(new THREE.CylinderGeometry(0.32, 0.32, 0.09, 24), MAT.steelDark);
    wL.rotation.z = Math.PI / 2;
    wL.position.set(-0.54, -0.25, 0.05);
    wheels.add(wL);
    const wR = wL.clone();
    wR.position.set(0.54, -0.25, 0.05);
    wheels.add(wR);
    const trail = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.08, 1.35), MAT.olive);
    trail.position.set(0, -0.35, -0.65);
    trail.rotation.x = 0.22;
    wheels.add(trail);
    addPart(root, "k57_carriage", "Giá súng có bánh xe & Càng súng", wheels, new THREE.Vector3(0, -0.55, 0));

    const ammoBox = new THREE.Group();
    const box = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.24, 0.32), MAT.olive);
    box.position.set(0.28, 0.12, -0.15);
    ammoBox.add(box);
    addPart(root, "k57_ammo", "Hộp dây băng đạn (250 viên)", ammoBox, new THREE.Vector3(0.75, 0.15, 0));

    return root;
  }

  function buildCoi60() {
    const root = new THREE.Group();

    const tube = new THREE.Group();
    const mainTube = new THREE.Mesh(new THREE.CylinderGeometry(0.085, 0.09, 1.55, 22), MAT.olive);
    mainTube.position.set(0, 0.15, 0.10);
    mainTube.rotation.x = 0.55;
    tube.add(mainTube);
    const breech = new THREE.Mesh(new THREE.SphereGeometry(0.095, 16, 12), MAT.steelDark);
    breech.position.set(0, -0.52, -0.32);
    tube.add(breech);
    addPart(root, "coi60_tube", "Nòng súng cối 60mm & Đuôi nòng", tube, new THREE.Vector3(0, 0.75, 0.35));

    const baseplate = new THREE.Group();
    const plate = new THREE.Mesh(new THREE.BoxGeometry(0.72, 0.08, 0.62), MAT.olive);
    plate.position.set(0, -0.62, -0.35);
    baseplate.add(plate);
    addPart(root, "coi60_baseplate", "Bàn đế chịu lực", baseplate, new THREE.Vector3(0, -0.55, -0.65));

    const bipod = new THREE.Group();
    const legL = new THREE.Mesh(new THREE.CylinderGeometry(0.025, 0.025, 0.98, 12), MAT.olive);
    legL.position.set(-0.28, -0.22, 0.36);
    legL.rotation.z = -0.28;
    bipod.add(legL);
    const legR = new THREE.Mesh(new THREE.CylinderGeometry(0.025, 0.025, 0.98, 12), MAT.olive);
    legR.position.set(0.28, -0.22, 0.36);
    legR.rotation.z = 0.28;
    bipod.add(legR);
    const collar = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.11, 0.16, 16), MAT.steelDark);
    collar.position.set(0, 0.22, 0.15);
    collar.rotation.x = 0.55;
    bipod.add(collar);
    addPart(root, "coi60_bipod", "Giá hai chân & Cơ cấu tầm hướng", bipod, new THREE.Vector3(0, -0.15, 0.75));

    const sight = new THREE.Group();
    const sBox = new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.14, 0.14), MAT.steelDark);
    sBox.position.set(-0.18, 0.28, 0.12);
    sight.add(sBox);
    addPart(root, "coi60_sight", "Kính ngắm quang học MP-41", sight, new THREE.Vector3(-0.65, 0.45, 0.25));

    // Bump thumbnail cache version via comment? No, handled in 3d.html
    const shell = new THREE.Group();
    const sBody = new THREE.Mesh(new THREE.SphereGeometry(0.08, 16, 12), MAT.olive);
    sBody.scale.set(0.8, 1.5, 0.8);
    sBody.position.set(0.55, 0.65, 0.55);
    sBody.rotation.x = 0.55;
    shell.add(sBody);
    const sTail = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.028, 0.16, 10), MAT.brass);
    sTail.position.set(0.55, 0.50, 0.44);
    sTail.rotation.x = 0.55;
    shell.add(sTail);
    const sFin1 = new THREE.Mesh(new THREE.BoxGeometry(0.11, 0.06, 0.01), MAT.steelBright);
    sFin1.position.set(0.55, 0.47, 0.42);
    sFin1.rotation.x = 0.55;
    shell.add(sFin1);
    const sFin2 = sFin1.clone();
    sFin2.rotation.z = Math.PI / 2;
    shell.add(sFin2);
    addPart(root, "coi60_ammo", "Đạn cối 60mm", shell, new THREE.Vector3(0.45, 0.65, 0.45));

    return root;
  }

  function buildBocPha() {
    const root = new THREE.Group();

    const block = new THREE.Group();
    const box = new THREE.Mesh(new THREE.BoxGeometry(0.95, 0.48, 0.62), MAT.olive);
    box.position.set(0, 0, 0);
    block.add(box);
    const wrap = new THREE.Mesh(new THREE.BoxGeometry(0.98, 0.12, 0.65), MAT.tnt);
    wrap.position.set(0, 0, 0);
    block.add(wrap);
    addPart(root, "bp_charge", "Khối thuốc nổ TNT / C4 bọc ngoài", block, new THREE.Vector3(0, -0.35, 0));

    const tube = new THREE.Group();
    const pipe = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.11, 1.55, 20), MAT.steelBright);
    pipe.rotation.z = Math.PI / 2;
    pipe.position.set(0, -0.45, 0.55);
    tube.add(pipe);
    addPart(root, "bp_tube", "Ống bọc phá dài (Phá hàng rào kẽm gai)", tube, new THREE.Vector3(0, -0.65, 0.75));

    const det = new THREE.Group();
    const cap = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.045, 0.35, 14), MAT.brass);
    cap.position.set(0, 0.35, 0);
    det.add(cap);
    addPart(root, "bp_detonator", "Kíp nổ số 8", det, new THREE.Vector3(0, 0.65, 0));

    const fuse = new THREE.Group();
    const cord = new THREE.Mesh(new THREE.CylinderGeometry(0.018, 0.018, 0.75, 10), MAT.bakelite);
    cord.position.set(0.18, 0.55, 0);
    cord.rotation.z = -0.45;
    fuse.add(cord);
    addPart(root, "bp_fuse", "Dây cháy chậm & Nụ xùy", fuse, new THREE.Vector3(0.55, 0.85, 0));

    return root;
  }

  function buildPK127() {
    const root = new THREE.Group();

    const barrel = new THREE.Group();
    const bTube = new THREE.Mesh(new THREE.CylinderGeometry(0.052, 0.062, 1.92, 22), MAT.steelDark);
    bTube.rotation.x = Math.PI / 2;
    bTube.position.set(0, 0.45, 0.85);
    barrel.add(bTube);
    // Cánh tản nhiệt dọc nòng 12,7mm
    for (let f = 0; f < 10; f++) {
      const fin = new THREE.Mesh(new THREE.CylinderGeometry(0.072, 0.072, 0.025, 16), MAT.steelDark);
      fin.rotation.x = Math.PI / 2;
      fin.position.set(0, 0.45, 0.35 + f * 0.11);
      barrel.add(fin);
    }
    // Loa giảm giật nhiều khe
    const muzzle = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.13, 0.28), MAT.steelBright);
    muzzle.position.set(0, 0.45, 1.88);
    barrel.add(muzzle);
    const muzzlePort = new THREE.Mesh(new THREE.BoxGeometry(0.146, 0.055, 0.16), MAT.rubber);
    muzzlePort.position.set(0, 0.45, 1.88);
    barrel.add(muzzlePort);
    addPart(root, "pk127_barrel", "Nòng súng 12,7mm & Loa giảm giật", barrel, new THREE.Vector3(0, 0.55, 0.95));

    const receiver = new THREE.Group();
    const rec = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.24, 1.05), MAT.steelDark);
    rec.position.set(0, 0.42, -0.35);
    receiver.add(rec);
    const handle = new THREE.Mesh(new THREE.BoxGeometry(0.30, 0.20, 0.15), MAT.wood);
    handle.position.set(0, 0.42, -0.95);
    receiver.add(handle);
    addPart(root, "pk127_receiver", "Hộp khóa nòng & Tay nắm kép", receiver, new THREE.Vector3(0, 0.45, -0.45));

    const sight = new THREE.Group();
    const ringSight = new THREE.Mesh(new THREE.TorusGeometry(0.16, 0.015, 8, 24), MAT.steelBright);
    ringSight.position.set(-0.22, 0.72, 0.05);
    sight.add(ringSight);
    addPart(root, "pk127_sight", "Kính ngắm phòng không vòng tròn", sight, new THREE.Vector3(-0.65, 0.75, 0));

    const tripod = new THREE.Group();
    const post = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.08, 0.72, 16), MAT.olive);
    post.position.set(0, 0.02, -0.15);
    tripod.add(post);
    const leg1 = new THREE.Mesh(new THREE.CylinderGeometry(0.03, 0.03, 1.15, 12), MAT.olive);
    leg1.position.set(0, -0.45, 0.42);
    leg1.rotation.x = -0.65;
    tripod.add(leg1);
    const leg2 = new THREE.Mesh(new THREE.CylinderGeometry(0.03, 0.03, 1.15, 12), MAT.olive);
    leg2.position.set(-0.42, -0.45, -0.48);
    leg2.rotation.x = 0.55;
    leg2.rotation.z = -0.45;
    tripod.add(leg2);
    const leg3 = leg2.clone();
    leg3.position.set(0.42, -0.45, -0.48);
    leg3.rotation.z = 0.45;
    tripod.add(leg3);
    addPart(root, "pk127_tripod", "Giá ba chân phòng không / bắn mặt đất", tripod, new THREE.Vector3(0, -0.65, 0));

    const ammo = new THREE.Group();
    const box = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.30, 0.38), MAT.olive);
    box.position.set(0.32, 0.38, -0.15);
    ammo.add(box);
    addPart(root, "pk127_ammo", "Hộp đạn 12,7×108 mm (50 viên)", ammo, new THREE.Vector3(0.75, 0.35, 0));

    return root;
  }

  function buildT54() {
    const root = new THREE.Group();

    // 1. Thân xe giáp nghiêng đặc trưng T-54/T-55 + chắn bùn + thùng dầu phụ + đèn pha
    const hull = new THREE.Group();
    const hullSide = makeExtruded([
      [-1.12, -0.32], [0.95, -0.32], [1.34, -0.10], [0.98, 0.08], [-1.12, 0.08]
    ], 1.18, MAT.olive, true);
    hullSide.rotation.y = -Math.PI / 2;
    hull.add(hullSide);

    // Chắn bùn hai bên che trên xích
    const fenderL = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.04, 2.38), MAT.olive);
    fenderL.position.set(-0.68, 0.02, 0.04);
    hull.add(fenderL);
    const fenderR = fenderL.clone();
    fenderR.position.x = 0.68;
    hull.add(fenderR);

    // 2 thùng nhiên liệu hình trụ phía sau
    const drumL = new THREE.Mesh(new THREE.CylinderGeometry(0.14, 0.14, 0.42, 16), MAT.olive);
    drumL.rotation.z = Math.PI / 2;
    drumL.position.set(-0.34, 0.18, -1.16);
    hull.add(drumL);
    const drumR = drumL.clone();
    drumR.position.x = 0.34;
    hull.add(drumR);

    // Đèn pha lái & kính quan sát lái xe
    const lamp = new THREE.Mesh(new THREE.CylinderGeometry(0.055, 0.065, 0.08, 12), MAT.brass);
    lamp.rotation.x = Math.PI / 2;
    lamp.position.set(-0.42, 0.11, 1.02);
    hull.add(lamp);
    const driverHatch = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.05, 0.24), MAT.steelDark);
    driverHatch.position.set(-0.26, 0.10, 0.72);
    hull.add(driverHatch);
    addPart(root, "t54_hull", "Thân xe bọc thép", hull, new THREE.Vector3(0, 0, 0));

    // 2. Hệ thống xích & 5 bánh chịu tải đôi + bánh dẫn hướng + bánh chủ động
    const tracks = new THREE.Group();
    [-0.68, 0.68].forEach((sideX) => {
      const beltTop = new THREE.Mesh(new THREE.BoxGeometry(0.25, 0.04, 2.15), MAT.rubber);
      beltTop.position.set(sideX, -0.08, 0.02);
      tracks.add(beltTop);
      const beltBot = new THREE.Mesh(new THREE.BoxGeometry(0.25, 0.04, 1.92), MAT.rubber);
      beltBot.position.set(sideX, -0.44, 0.02);
      tracks.add(beltBot);

      // 5 bánh chịu tải đặc trưng T-54/55 (khe hở giữa bánh 1 và 2!)
      const wheelZs = [-0.74, -0.34, 0.06, 0.46, 0.88];
      wheelZs.forEach((wz) => {
        const tire = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.18, 0.22, 18), MAT.rubber);
        tire.rotation.z = Math.PI / 2;
        tire.position.set(sideX, -0.26, wz);
        tracks.add(tire);
        const rim = new THREE.Mesh(new THREE.CylinderGeometry(0.125, 0.125, 0.23, 14), MAT.olive);
        rim.rotation.z = Math.PI / 2;
        rim.position.set(sideX, -0.26, wz);
        tracks.add(rim);
        const hub = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.045, 0.245, 10), MAT.steelDark);
        hub.rotation.z = Math.PI / 2;
        hub.position.set(sideX, -0.26, wz);
        tracks.add(hub);
      });
      // Bánh chủ động sau & dẫn hướng trước
      const sprocket = new THREE.Mesh(new THREE.CylinderGeometry(0.15, 0.15, 0.23, 12), MAT.steelDark);
      sprocket.rotation.z = Math.PI / 2;
      sprocket.position.set(sideX, -0.18, -1.06);
      tracks.add(sprocket);
      const idler = sprocket.clone();
      idler.position.set(sideX, -0.16, 1.12);
      tracks.add(idler);
    });
    addPart(root, "t54_tracks", "Hệ thống xích & Bánh chịu tải", tracks, new THREE.Vector3(0, -0.65, 0));

    // 3. Tháp pháo đúc bán cầu + nắp chỉ huy + kính ngắm + đèn hồng ngoại
    const turret = new THREE.Group();
    const dome = new THREE.Mesh(new THREE.SphereGeometry(0.56, 24, 14, 0, Math.PI * 2, 0, Math.PI * 0.56), MAT.olive);
    dome.scale.set(1.06, 0.66, 1.24);
    dome.position.set(0, 0.06, 0.06);
    turret.add(dome);
    const ringBase = new THREE.Mesh(new THREE.CylinderGeometry(0.58, 0.60, 0.06, 24), MAT.steelDark);
    ringBase.position.set(0, 0.09, 0.06);
    turret.add(ringBase);
    const cupola = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.19, 0.09, 16), MAT.olive);
    cupola.position.set(-0.22, 0.42, 0.02);
    turret.add(cupola);
    const loaderHatch = new THREE.Mesh(new THREE.CylinderGeometry(0.15, 0.15, 0.05, 14), MAT.steelDark);
    loaderHatch.position.set(0.24, 0.40, 0.05);
    turret.add(loaderHatch);
    const mantlet = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.24, 0.22), MAT.steelDark);
    mantlet.position.set(0, 0.23, 0.62);
    turret.add(mantlet);
    const irLamp = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.06, 0.08, 12), MAT.steelDark);
    irLamp.rotation.x = Math.PI / 2;
    irLamp.position.set(0.26, 0.25, 0.66);
    turret.add(irLamp);
    addPart(root, "t54_turret", "Tháp pháo đúc bán cầu", turret, new THREE.Vector3(0, 0.65, 0));

    // 4. Pháo chính 100mm D-10T2S có bầu hút khói ở đầu nòng
    const gun = new THREE.Group();
    const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.048, 0.068, 2.02, 22), MAT.olive);
    barrel.rotation.x = Math.PI / 2;
    barrel.position.set(0, 0.23, 1.48);
    gun.add(barrel);
    const evac = new THREE.Mesh(new THREE.CylinderGeometry(0.078, 0.078, 0.30, 20), MAT.olive);
    evac.rotation.x = Math.PI / 2;
    evac.position.set(0, 0.23, 2.16);
    gun.add(evac);
    const bore = new THREE.Mesh(new THREE.CylinderGeometry(0.032, 0.032, 0.04, 14), MAT.rubber);
    bore.rotation.x = Math.PI / 2;
    bore.position.set(0, 0.23, 2.49);
    gun.add(bore);
    addPart(root, "t54_gun", "Pháo chính 100mm (D-10T2S)", gun, new THREE.Vector3(0, 0.45, 1.25));

    // 5. Súng máy phòng không DShK 12,7mm trên nóc
    const mg = new THREE.Group();
    const mount = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.025, 0.18, 10), MAT.steelDark);
    mount.position.set(0.24, 0.48, 0.10);
    mg.add(mount);
    const rec = new THREE.Mesh(new THREE.BoxGeometry(0.065, 0.065, 0.24), MAT.steelDark);
    rec.position.set(0.24, 0.56, 0.08);
    mg.add(rec);
    const dshk = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.024, 0.68, 12), MAT.steelDark);
    dshk.rotation.x = Math.PI / 2;
    dshk.position.set(0.24, 0.56, 0.44);
    mg.add(dshk);
    const aBox = new THREE.Mesh(new THREE.BoxGeometry(0.09, 0.10, 0.14), MAT.olive);
    aBox.position.set(0.32, 0.54, 0.08);
    mg.add(aBox);
    addPart(root, "t54_mg", "Súng máy phòng không 12,7mm trên nóc", mg, new THREE.Vector3(0.45, 0.95, 0.25));

    // 6. Khoang động cơ Diesel V-55 có lưới tản nhiệt
    const engine = new THREE.Group();
    const deck = new THREE.Mesh(new THREE.BoxGeometry(0.92, 0.10, 0.64), MAT.olive);
    deck.position.set(0, 0.10, -0.76);
    engine.add(deck);
    for (let i = 0; i < 4; i++) {
      const louver = new THREE.Mesh(new THREE.BoxGeometry(0.76, 0.02, 0.06), MAT.steelDark);
      louver.position.set(0, 0.155, -0.58 - i * 0.12);
      engine.add(louver);
    }
    const exhaust = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.08, 0.22), MAT.steelDark);
    exhaust.position.set(-0.56, 0.06, -0.72);
    engine.add(exhaust);
    addPart(root, "t54_engine", "Khoang động cơ Diesel V-55", engine, new THREE.Vector3(0, 0.45, -0.95));

    return root;
  }

  function buildSu30() {
    const root = new THREE.Group();

    // 1. Thân máy bay vuốt nhọn, mũi radar, sống lưng & ống pitot
    const fuselage = new THREE.Group();
    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.17, 0.23, 2.25, 22), MAT.jetMetal);
    body.rotation.x = Math.PI / 2;
    body.scale.set(1.18, 0.72, 1.0);
    body.position.set(0, 0, -0.05);
    fuselage.add(body);

    const spine = new THREE.Mesh(new THREE.SphereGeometry(0.15, 16, 12), MAT.jetMetal);
    spine.scale.set(0.78, 0.68, 5.2);
    spine.position.set(0, 0.11, -0.15);
    fuselage.add(spine);

    // Mũi radar chóp nhọn + ống pitot
    const nose = new THREE.Mesh(new THREE.ConeGeometry(0.175, 0.78, 22), MAT.jetDark);
    nose.rotation.x = Math.PI / 2;
    nose.scale.set(1.02, 0.78, 1.0);
    nose.position.set(0, -0.01, 1.44);
    fuselage.add(nose);
    const pitot = new THREE.Mesh(new THREE.CylinderGeometry(0.006, 0.012, 0.34, 8), MAT.steelBright);
    pitot.rotation.x = Math.PI / 2;
    pitot.position.set(0, -0.01, 1.98);
    fuselage.add(pitot);

    // Cặp cửa hút gió vuông hai bên bụng
    [-0.24, 0.24].forEach((sx) => {
      const intake = new THREE.Mesh(new THREE.BoxGeometry(0.20, 0.14, 0.88), MAT.jetDark);
      intake.position.set(sx, -0.10, 0.05);
      fuselage.add(intake);
    });
    // Cặp cánh mũi (Canards) đặc trưng Su-30MK2
    const canardL = makeExtruded([[0, 0.60], [-0.46, 0.30], [-0.42, 0.18], [0, 0.34]], 0.025, MAT.jetMetal, false);
    canardL.rotation.x = Math.PI / 2;
    canardL.position.set(-0.14, 0.02, 0);
    fuselage.add(canardL);
    const canardR = makeExtruded([[0, 0.60], [0.46, 0.30], [0.42, 0.18], [0, 0.34]], 0.025, MAT.jetMetal, false);
    canardR.rotation.x = Math.PI / 2;
    canardR.position.set(0.14, 0.02, 0);
    fuselage.add(canardR);
    addPart(root, "su30_fuselage", "Thân máy bay & Mũi radar", fuselage, new THREE.Vector3(0, 0, 0));

    // 2. Buồng lái 2 phi công kính mạ vàng trong suốt có khung vòm
    const canopy = new THREE.Group();
    const glass = new THREE.Mesh(new THREE.SphereGeometry(0.155, 20, 14), MAT.canopyGlass);
    glass.scale.set(0.84, 0.72, 2.75);
    glass.position.set(0, 0.155, 0.64);
    canopy.add(glass);
    const arch = new THREE.Mesh(new THREE.TorusGeometry(0.125, 0.012, 8, 16, Math.PI), MAT.jetDark);
    arch.position.set(0, 0.15, 0.72);
    canopy.add(arch);
    addPart(root, "su30_canopy", "Buồng lái 2 phi công", canopy, new THREE.Vector3(0, 0.68, 0.45));

    // 3. Cánh chính hình thang xuôi sau + 4 giá treo & tên lửa không đối không
    const wings = new THREE.Group();
    const wingL = makeExtruded([[0.12, 0.38], [1.38, -0.34], [1.38, -0.58], [0.16, -0.52]], 0.036, MAT.jetMetal, true);
    wingL.rotation.x = Math.PI / 2;
    wingL.rotation.y = Math.PI;
    wings.add(wingL);
    const wingR = makeExtruded([[0.12, 0.38], [1.38, -0.34], [1.38, -0.58], [0.16, -0.52]], 0.036, MAT.jetMetal, true);
    wingR.rotation.x = Math.PI / 2;
    wings.add(wingR);

    // Tên lửa gắn dưới cánh
    [-0.68, 0.68, -1.04, 1.04].forEach((px, idx) => {
      const m = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.022, idx < 2 ? 0.62 : 0.46, 10), MAT.missileWhite);
      m.rotation.x = Math.PI / 2;
      m.position.set(px, -0.055, idx < 2 ? -0.18 : -0.32);
      wings.add(m);
      const tip = new THREE.Mesh(new THREE.ConeGeometry(0.022, 0.08, 10), MAT.redAccent);
      tip.rotation.x = Math.PI / 2;
      tip.position.set(px, -0.055, idx < 2 ? 0.17 : -0.05);
      wings.add(tip);
    });
    addPart(root, "su30_wings", "Cánh chính & Giá treo vũ khí", wings, new THREE.Vector3(0, 0.35, 0));

    // 4. Cụm đuôi đứng kép (nghiêng góc) & cánh lái ngang hình thang
    const tail = new THREE.Group();
    const finShape = [[0, 0], [-0.42, 0], [-0.62, 0.58], [-0.36, 0.58]];
    const finL = makeExtruded(finShape, 0.03, MAT.jetDark, true);
    finL.rotation.y = -Math.PI / 2;
    finL.position.set(-0.30, 0.08, -0.68);
    finL.rotation.z = 0.12;
    tail.add(finL);
    const finR = finL.clone();
    finR.position.x = 0.30;
    finR.rotation.z = -0.12;
    tail.add(finR);

    const hStabR = makeExtruded([[0.18, -0.78], [0.84, -1.16], [0.84, -1.32], [0.18, -1.24]], 0.026, MAT.jetMetal, false);
    hStabR.rotation.x = Math.PI / 2;
    tail.add(hStabR);
    const hStabL = makeExtruded([[0.18, -0.78], [0.84, -1.16], [0.84, -1.32], [0.18, -1.24]], 0.026, MAT.jetMetal, false);
    hStabL.rotation.x = Math.PI / 2;
    hStabL.rotation.y = Math.PI;
    tail.add(hStabL);
    addPart(root, "su30_tail", "Cụm đuôi đứng kép & Cánh lái", tail, new THREE.Vector3(0, 0.65, -0.85));

    // 5. 2 Động cơ phản lực AL-31FP có loa phụt nhiều cánh
    const engines = new THREE.Group();
    [-0.19, 0.19].forEach((ex) => {
      const eng = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.125, 0.92, 18), MAT.steelDark);
      eng.rotation.x = Math.PI / 2;
      eng.position.set(ex, -0.04, -0.86);
      engines.add(eng);
      const nozzle = new THREE.Mesh(new THREE.CylinderGeometry(0.095, 0.112, 0.24, 16), MAT.steelBright);
      nozzle.rotation.x = Math.PI / 2;
      nozzle.position.set(ex, -0.04, -1.38);
      engines.add(nozzle);
      const afterburner = new THREE.Mesh(new THREE.CylinderGeometry(0.075, 0.075, 0.04, 14), MAT.brass);
      afterburner.rotation.x = Math.PI / 2;
      afterburner.position.set(ex, -0.04, -1.49);
      engines.add(afterburner);
    });
    addPart(root, "su30_engines", "2 Động cơ phản lực AL-31FP", engines, new THREE.Vector3(0, -0.45, -0.95));

    return root;
  }

  function buildMin() {
    const root = new THREE.Group();

    const body = new THREE.Group();
    const disc = new THREE.Mesh(new THREE.CylinderGeometry(0.62, 0.62, 0.24, 28), MAT.olive);
    disc.position.set(0, -0.05, 0);
    body.add(disc);
    addPart(root, "min_body", "Vỏ kim loại / Nhựa mìn chống tăng", body, new THREE.Vector3(0, -0.35, 0));

    const charge = new THREE.Group();
    const tntDisc = new THREE.Mesh(new THREE.CylinderGeometry(0.54, 0.54, 0.16, 26), MAT.tnt);
    tntDisc.position.set(0, -0.05, 0);
    charge.add(tntDisc);
    addPart(root, "min_charge", "Thuốc nổ chính (TNT 5,7 kg)", charge, new THREE.Vector3(0, 0.15, 0));

    const fuze = new THREE.Group();
    const plate = new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.24, 0.08, 22), MAT.steelDark);
    plate.position.set(0, 0.12, 0);
    fuze.add(plate);
    addPart(root, "min_fuze", "Ngòi nổ đè nổ MV-5", fuze, new THREE.Vector3(0, 0.65, 0));

    const claymore = new THREE.Group();
    const cBody = new THREE.Mesh(new THREE.BoxGeometry(0.65, 0.28, 0.12), MAT.olive);
    cBody.position.set(0, -0.05, 0.85);
    claymore.add(cBody);
    addPart(root, "min_claymore", "Mìn định hướng (MDH) kèm chân gập", claymore, new THREE.Vector3(0, 0.25, 0.85));

    return root;
  }

  function buildBom() {
    const root = new THREE.Group();

    const body = new THREE.Group();
    const mainBody = new THREE.Mesh(new THREE.CylinderGeometry(0.28, 0.24, 1.55, 24), MAT.olive);
    mainBody.rotation.x = Math.PI / 2;
    mainBody.position.set(0, 0, 0);
    body.add(mainBody);
    const nose = new THREE.Mesh(new THREE.SphereGeometry(0.28, 22, 14), MAT.olive);
    nose.scale.set(1, 1, 1.35);
    nose.position.set(0, 0, 0.78);
    body.add(nose);
    addPart(root, "bom_body", "Thân bom thép & Thuốc nổ", body, new THREE.Vector3(0, 0, 0));

    const fuze = new THREE.Group();
    const tip = new THREE.Mesh(new THREE.CylinderGeometry(0.04, 0.07, 0.18, 16), MAT.steelBright);
    tip.rotation.x = Math.PI / 2;
    tip.position.set(0, 0, 1.20);
    fuze.add(tip);
    addPart(root, "bom_fuze", "Ngòi nổ đầu & Ngòi nổ đuôi", fuze, new THREE.Vector3(0, 0, 0.85));

    const fins = new THREE.Group();
    const ring = new THREE.Mesh(new THREE.CylinderGeometry(0.26, 0.28, 0.28, 20, 1, true), MAT.steelDark);
    ring.rotation.x = Math.PI / 2;
    ring.position.set(0, 0, -1.05);
    fins.add(ring);
    const finH = new THREE.Mesh(new THREE.BoxGeometry(0.68, 0.025, 0.45), MAT.steelDark);
    finH.position.set(0, 0, -0.98);
    fins.add(finH);
    const finV = new THREE.Mesh(new THREE.BoxGeometry(0.025, 0.68, 0.45), MAT.steelDark);
    finV.position.set(0, 0, -0.98);
    fins.add(finV);
    addPart(root, "bom_fins", "Cụm cánh đuôi ổn định", fins, new THREE.Vector3(0, 0, -0.85));

    const lug = new THREE.Group();
    const hook1 = new THREE.Mesh(new THREE.TorusGeometry(0.06, 0.018, 8, 16), MAT.steelBright);
    hook1.position.set(0, 0.30, 0.15);
    lug.add(hook1);
    const hook2 = hook1.clone();
    hook2.position.set(0, 0.30, -0.15);
    lug.add(hook2);
    addPart(root, "bom_lugs", "Móc treo bom lên máy bay", lug, new THREE.Vector3(0, 0.65, 0));

    return root;
  }

  function buildUavJammer() {
    const root = new THREE.Group();

    const body = new THREE.Group();
    const housing = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.16, 0.95), MAT.olive);
    body.add(housing);
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.065, 0.24, 0.085), MAT.steelDark);
    grip.position.set(0, -0.18, -0.14);
    grip.rotation.x = 0.24;
    body.add(grip);
    const rail = new THREE.Mesh(new THREE.BoxGeometry(0.055, 0.025, 0.42), MAT.steelBright);
    rail.position.set(0, 0.095, -0.05);
    body.add(rail);
    addPart(root, "uav_body", "Thân súng & Tay nắm công thái học", body, new THREE.Vector3(0, 0, 0));

    const emitter = new THREE.Group();
    const moduleBox = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.12, 0.46), MAT.steelDark);
    moduleBox.position.set(0, 0, 0.56);
    emitter.add(moduleBox);
    const fin1 = new THREE.Mesh(new THREE.BoxGeometry(0.17, 0.015, 0.40), MAT.steelBright);
    fin1.position.set(0, 0.04, 0.56);
    emitter.add(fin1);
    addPart(root, "uav_emitter", "Khối phát nhiễu đa băng tần", emitter, new THREE.Vector3(0, 0.18, 0.55));

    const antenna = new THREE.Group();
    const shroud = new THREE.Mesh(new THREE.CylinderGeometry(0.13, 0.10, 0.42, 16), MAT.steelDark);
    shroud.rotation.x = Math.PI / 2;
    shroud.position.set(0, 0, 1.02);
    antenna.add(shroud);
    const coreRod = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.022, 0.52, 10), MAT.brass);
    coreRod.rotation.x = Math.PI / 2;
    coreRod.position.set(0, 0, 1.08);
    antenna.add(coreRod);
    addPart(root, "uav_antenna", "Cụm ăng-ten định hướng", antenna, new THREE.Vector3(0, 0, 1.15));

    const optic = new THREE.Group();
    const sightBody = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.042, 0.18, 12), MAT.steelDark);
    sightBody.rotation.x = Math.PI / 2;
    sightBody.position.set(0, 0.155, -0.04);
    optic.add(sightBody);
    const lens = new THREE.Mesh(new THREE.CylinderGeometry(0.036, 0.036, 0.015, 12), MAT.brass);
    lens.rotation.x = Math.PI / 2;
    lens.position.set(0, 0.155, 0.05);
    optic.add(lens);
    addPart(root, "uav_optic", "Kính ngắm điểm đỏ (Red Dot)", optic, new THREE.Vector3(0, 0.62, 0));

    const battery = new THREE.Group();
    const pack = new THREE.Mesh(new THREE.BoxGeometry(0.13, 0.14, 0.28), MAT.steelBright);
    pack.position.set(0, -0.14, -0.38);
    battery.add(pack);
    addPart(root, "uav_battery", "Khối pin Lithium rời", battery, new THREE.Vector3(0, -0.65, -0.15));

    const stock = new THREE.Group();
    const butt = new THREE.Mesh(new THREE.BoxGeometry(0.075, 0.20, 0.42), MAT.steelDark);
    butt.position.set(0, -0.02, -0.68);
    stock.add(butt);
    addPart(root, "uav_stock", "Báng tì vai chống trượt", stock, new THREE.Vector3(0, 0, -0.85));

    return root;
  }

  function createProceduralRoot(weaponId) {
    switch (weaponId) {
      case "k54": return buildK54();
      case "stv215": return buildSTV215();
      case "luudan_f1": return buildF1();
      case "b41": return buildB41();
      case "uav_jammer": return buildUavJammer();
      case "ckc": return buildCKC();
      case "rpk": return buildRPK();
      case "k57": return buildK57();
      case "coi60": return buildCoi60();
      case "bocpha": return buildBocPha();
      case "pk127": return buildPK127();
      case "t54": return buildT54();
      case "su30": return buildSu30();
      case "min_chongtang": return buildMin();
      case "bom_pha": return buildBom();
      case "ak47":
      default:
        return buildAK47();
    }
  }

  function loadProceduralWeapon(weaponId) {
    clearCurrentWeapon();
    currentWeaponId = weaponId || "ak47";
    weaponRoot = createProceduralRoot(currentWeaponId);
    scene.add(weaponRoot);
    if (typeof initSimForWeapon === "function") initSimForWeapon(currentWeaponId);
    createPins();
    resetCamera();
  }

  function setupLoadedGltf(gltfScene) {
    clearCurrentWeapon();
    const box = new THREE.Box3().setFromObject(gltfScene);
    const size = new THREE.Vector3();
    const center = new THREE.Vector3();
    box.getSize(size);
    box.getCenter(center);

    const maxDim = Math.max(size.x, size.y, size.z, 0.001);
    const scale = 2.6 / maxDim;
    gltfScene.scale.setScalar(scale);
    gltfScene.position.sub(center.multiplyScalar(scale));

    const root = new THREE.Group();
    root.add(gltfScene);
    weaponRoot = root;
    scene.add(weaponRoot);

    const modelCenter = new THREE.Vector3(0, 0, 0);
    let idx = 1;
    gltfScene.traverse((obj) => {
      if (obj.isMesh) {
        obj.material = obj.material ? obj.material.clone() : cloneMat(MAT.steelDark);
        const mBox = new THREE.Box3().setFromObject(obj);
        const mCenter = new THREE.Vector3();
        mBox.getCenter(mCenter);
        const dir = mCenter.clone().sub(modelCenter);
        if (dir.lengthSq() < 0.001) {
          dir.set((idx % 3) - 1, 0.6, ((idx + 1) % 3) - 1);
        }
        dir.normalize().multiplyScalar(0.9);
        const pId = `custom_mesh_${idx}`;
        const pName = obj.name && obj.name.trim() ? obj.name.trim() : `Chi tiết ${idx}`;
        obj.userData.partId = pId;
        obj.userData.partName = pName;
        partEntries.push({
          id: pId,
          name: pName,
          group: obj,
          basePos: obj.position.clone(),
          explodeVec: dir,
          localAnchor: mCenter.sub(obj.position),
          pinEl: null
        });
        idx++;
      }
    });

    if (partEntries.length <= 20) {
      createPins();
    }
    resetCamera();
  }

  function resetCamera() {
    camera.position.set(2.8, 1.35, 3.3);
    controls.target.set(0, 0, 0);
    controls.update();
  }

  // Raycasting khi chạm màn hình
  const raycaster = new THREE.Raycaster();
  const pointerDownPos = new THREE.Vector2();
  const pointer = new THREE.Vector2();

  renderer.domElement.addEventListener("pointerdown", (e) => {
    pointerDownPos.set(e.clientX, e.clientY);
  });

  renderer.domElement.addEventListener("pointerup", (e) => {
    const dist = Math.hypot(e.clientX - pointerDownPos.x, e.clientY - pointerDownPos.y);
    if (dist > 10 || !weaponRoot) return;

    const rect = renderer.domElement.getBoundingClientRect();
    pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
    pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;

    raycaster.setFromCamera(pointer, camera);
    const hits = raycaster.intersectObjects(weaponRoot.children, true);
    if (hits.length > 0) {
      const hitObj = hits[0].object;
      if (hitObj.userData && hitObj.userData.partId) {
        selectPartById(hitObj.userData.partId, true);
      }
    }
  });

  function resizeViewer() {
    const w = container.clientWidth;
    const h = container.clientHeight;
    if (w > 0 && h > 0) {
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    }
  }

  window.addEventListener("resize", resizeViewer);
  if (window.ResizeObserver) {
    new ResizeObserver(resizeViewer).observe(container);
  }

  let lastFrameTime = performance.now();
  function animate() {
    requestAnimationFrame(animate);
    const now = performance.now();
    const dt = Math.min(0.05, Math.max(0.001, (now - lastFrameTime) / 1000));
    lastFrameTime = now;
    if (typeof stepSim === "function") stepSim(dt);
    controls.update();
    renderer.render(scene, camera);
    updatePins();
  }
  animate();

  // API giao tiếp với Kotlin
  const glbMemCache = new Map();

  function openGlbIdb() {
    return new Promise((resolve, reject) => {
      if (!window.indexedDB) {
        reject(new Error("NO_IDB"));
        return;
      }
      const req = window.indexedDB.open("bdbp_glb_cache_v1", 1);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains("models")) {
          db.createObjectStore("models");
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  function idbGetGlb(url) {
    return openGlbIdb().then((db) => new Promise((resolve) => {
      try {
        const tx = db.transaction("models", "readonly");
        const req = tx.objectStore("models").get(url);
        req.onsuccess = () => resolve(req.result || null);
        req.onerror = () => resolve(null);
      } catch (_e) {
        resolve(null);
      }
    })).catch(() => null);
  }

  function idbPutGlb(url, buffer) {
    return openGlbIdb().then((db) => new Promise((resolve) => {
      try {
        const tx = db.transaction("models", "readwrite");
        tx.objectStore("models").put(buffer, url);
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => resolve(false);
      } catch (_e) {
        resolve(false);
      }
    })).catch(() => false);
  }

  async function loadGlbArrayBuffer(glbUrl, onProgress) {
    if (glbMemCache.has(glbUrl)) {
      return { buffer: glbMemCache.get(glbUrl), fromCache: true };
    }
    const diskBuf = await idbGetGlb(glbUrl);
    if (diskBuf && diskBuf.byteLength > 0) {
      glbMemCache.set(glbUrl, diskBuf);
      return { buffer: diskBuf, fromCache: true };
    }

    const res = await fetch(glbUrl);
    if (!res.ok) throw new Error("HTTP " + res.status);
    const total = Number(res.headers.get("content-length") || 0);
    if (!res.body || !res.body.getReader) {
      const buf = await res.arrayBuffer();
      glbMemCache.set(glbUrl, buf);
      idbPutGlb(glbUrl, buf);
      return { buffer: buf, fromCache: false };
    }

    const reader = res.body.getReader();
    const chunks = [];
    let loaded = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      if (value) {
        chunks.push(value);
        loaded += value.byteLength;
        if (onProgress) {
          const pct = total > 0 ? Math.min(99, Math.round((loaded * 100) / total)) : 0;
          onProgress(pct, loaded / (1024 * 1024), total / (1024 * 1024));
        }
      }
    }
    const merged = new Uint8Array(loaded);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.byteLength;
    }
    const buf = merged.buffer;
    glbMemCache.set(glbUrl, buf);
    idbPutGlb(glbUrl, buf);
    return { buffer: buf, fromCache: false };
  }

  window.WeaponEngine = {
    loadWeapon: function (weaponId, glbUrl, hooks) {
      // Giải phóng WebGL renderer phụ của thumbnail để tránh tràn giới hạn WebGL context trên điện thoại
      if (window._bdbpThumbEnv && window._bdbpThumbEnv.renderer) {
        try { window._bdbpThumbEnv.renderer.dispose(); } catch (_e) {}
        window._bdbpThumbEnv = null;
      }
      resizeViewer();
      const h = hooks || {};
      if (glbUrl && glbUrl.length > 0 && THREE.GLTFLoader) {
        loadGlbArrayBuffer(glbUrl, h.onProgress).then(({ buffer, fromCache }) => {
          const loader = new THREE.GLTFLoader();
          loader.parse(
            buffer,
            "",
            function (gltf) {
              setupLoadedGltf(gltf.scene);
              if (h.onReady) h.onReady(fromCache);
            },
            function () {
              loadProceduralWeapon(weaponId);
              if (h.onError) h.onError();
            }
          );
        }).catch(() => {
          loadProceduralWeapon(weaponId);
          if (h.onError) h.onError();
        });
      } else {
        loadProceduralWeapon(weaponId);
        if (h.onReady) h.onReady(true);
      }
    },
    setExplode: function (percent) {
      explodeFactor = Math.max(0, Math.min(1, Number(percent) / 100));
      partEntries.forEach((entry) => {
        entry.group.position.copy(entry.basePos).addScaledVector(entry.explodeVec, explodeFactor);
      });
    },
    setAutoRotate: function (enabled) {
      controls.autoRotate = Boolean(enabled);
    },
    setWireframe: function (enabled) {
      wireframeEnabled = Boolean(enabled);
      applyHighlight();
    },
    setShowLabels: function (enabled) {
      showPins = Boolean(enabled);
    },
    highlightPart: function (partId) {
      selectPartById(partId, false);
    },
    resetView: function () {
      resetCamera();
    },
    setTheme: function (isLight) {
      applyStudioTheme(Boolean(isLight));
    },
    renderThumbnail: function (weaponId, glbUrl, callback) {
      var finished = false;
      var finish = function (url) {
        if (finished) return;
        finished = true;
        if (callback) callback(url || "");
      };
      try {
        if (!window._bdbpThumbEnv) {
          const r = new THREE.WebGLRenderer({ alpha: true, antialias: true, preserveDrawingBuffer: true });
          r.setSize(320, 180);
          r.outputEncoding = THREE.sRGBEncoding;
          r.toneMapping = THREE.ACESFilmicToneMapping;
          r.toneMappingExposure = 1.25;
          const s = new THREE.Scene();
          s.add(new THREE.HemisphereLight(0xeef8f0, 0x1e2820, 1.05));
          const k = new THREE.DirectionalLight(0xffffff, 1.4);
          k.position.set(4, 6, 5);
          s.add(k);
          const rim = new THREE.DirectionalLight(0xfbc02d, 0.6);
          rim.position.set(-5, 3, -4);
          s.add(rim);
          const cam = new THREE.PerspectiveCamera(36, 320 / 180, 0.05, 100);
          cam.position.set(2.2, 0.85, 2.55);
          cam.lookAt(0, 0, 0);
          window._bdbpThumbEnv = { renderer: r, scene: s, camera: cam };
        }
        const env = window._bdbpThumbEnv;
        const snapshot = function (obj) {
          try {
            const box = new THREE.Box3().setFromObject(obj);
            const size = new THREE.Vector3();
            const center = new THREE.Vector3();
            box.getSize(size);
            box.getCenter(center);
            const maxDim = Math.max(size.x, size.y, size.z, 0.001);
            const scale = 2.45 / maxDim;
            const wrap = new THREE.Group();
            obj.scale.multiplyScalar(scale);
            obj.position.sub(center.multiplyScalar(scale));
            wrap.add(obj);
            env.scene.add(wrap);
            env.renderer.render(env.scene, env.camera);
            const url = env.renderer.domElement.toDataURL("image/jpeg", 0.82);
            env.scene.remove(wrap);
            finish(url);
          } catch (_snapErr) {
            finish("");
          }
        };
        if (glbUrl && glbUrl.length > 0 && THREE.GLTFLoader) {
          const fallbackTimer = setTimeout(function () {
            if (!finished) snapshot(createProceduralRoot(weaponId));
          }, 10000);
          const loader = new THREE.GLTFLoader();
          loader.load(
            glbUrl,
            function (gltf) {
              clearTimeout(fallbackTimer);
              if (finished) return;
              try {
                snapshot(gltf.scene);
              } catch (_e) {
                snapshot(createProceduralRoot(weaponId));
              }
            },
            undefined,
            function () {
              clearTimeout(fallbackTimer);
              if (!finished) snapshot(createProceduralRoot(weaponId));
            }
          );
        } else {
          snapshot(createProceduralRoot(weaponId));
        }
      } catch (_e) {
        finish("");
      }
    },
    disposeAll: function () {
      clearCurrentWeapon();
      renderer.dispose();
    },
    getSimConfig: function () {
      return getActiveSimConfig();
    },
    getSimState: function () {
      return Object.assign({}, simState, { config: getActiveSimConfig() });
    },
    setSimMode: function (mode) {
      setSimModeInternal(mode);
    },
    setSimSpeed: function (speed) {
      simState.speed = Number(speed) || 1;
      notifySim();
    },
    toggleSimPause: function () {
      simState.paused = !simState.paused;
      notifySim();
      return simState.paused;
    },
    toggleSimCover: function () {
      toggleCoverInternal();
      return simState.coverOpen;
    },
    toggleSimXRay: function () {
      toggleXRayInternal();
      return simState.xrayOn;
    },
    rackAction: function () {
      rackSimInternal();
    },
    triggerAction: function (hold) {
      triggerSimInternal(hold);
    },
    releaseTrigger: function () {
      simState.holdingFire = false;
    },
    reloadAction: function () {
      reloadSimInternal();
    },
    setCameraPreset: function (presetKey) {
      applyCameraPreset(presetKey);
    },
    setDisassemblyStep: function (stepIdx, totalSteps) {
      applyDisassemblyStepInternal(stepIdx, totalSteps);
    },
    onSimUpdate: function (cb) {
      simListener = typeof cb === "function" ? cb : null;
      notifySim();
    }
  };

  // ==================== HỆ THỐNG MÔ PHỎNG NGUYÊN LÝ 16 VŨ KHÍ / XE / MÁY BAY ====================
  let currentWeaponId = "ak47";
  let simListener = null;
  let simFxGroup = null;
  let simCasings = [];
  let simProjectiles = [];
  let simWaves = [];

  const SIM_CONFIGS = {
    ak47: {
      kind: "gun", title: "Nguyên lý bắn & Khóa nòng (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "semi", label: "Phát một" }, { id: "auto", label: "Liên thanh" }],
      maxAmmo: 30, unit: "viên", rackLabel: "Lên đạn (Pha 2)", fireLabel: "Bóp cò (Bắn)", reloadLabel: "Nạp hộp mới",
      coverPart: "ak_cover", coverLabel: "Mở nắp hộp khóa nòng",
      xrayParts: ["ak_receiver", "ak_cover", "ak_handguard"],
      boltPart: "ak_bolt", boltAxis: "z", boltDir: -1, boltDist: 0.35,
      muzzle: [0, 0.06, 1.55], eject: [0.08, 0.12, 0.05],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.8, 1.35, 3.3], target: [0, 0, 0] },
        { key: "chamber", label: "Buồng đạn & Khóa nòng", pos: [0.95, 0.45, 0.35], target: [0, 0.05, 0.0] },
        { key: "gas", label: "Lỗ trích khí & Đầu nòng", pos: [1.15, 0.35, 1.15], target: [0, 0.06, 0.75] }
      ]
    },
    stv215: {
      kind: "gun", title: "Nguyên lý bắn STV-215 (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "semi", label: "Phát một" }, { id: "auto", label: "Liên thanh" }],
      maxAmmo: 30, unit: "viên", rackLabel: "Kéo tay lên đạn", fireLabel: "Bóp cò (Bắn)", reloadLabel: "Nạp hộp mới",
      coverPart: "stv_cover", coverLabel: "Mở nắp hộp khóa nòng",
      xrayParts: ["stv_receiver", "stv_cover", "stv_handguard"],
      boltPart: "stv_bolt", boltAxis: "z", boltDir: -1, boltDist: 0.32,
      muzzle: [0, 0.05, 1.25], eject: [0.08, 0.12, 0.04],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.6, 1.25, 3.0], target: [0, 0, 0] },
        { key: "chamber", label: "Hộp khóa nòng & Tay kéo", pos: [-0.95, 0.45, 0.35], target: [0, 0.05, 0] },
        { key: "gas", label: "Ốp lót & Loa che lửa", pos: [1.05, 0.35, 1.1], target: [0, 0.05, 0.7] }
      ]
    },
    ckc: {
      kind: "gun", title: "Nguyên lý bắn bán tự động CKC (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "semi", label: "Phát một" }],
      maxAmmo: 10, unit: "viên", rackLabel: "Kéo khóa nòng", fireLabel: "Bóp cò (Bắn)", reloadLabel: "Nạp kẹp 10 viên",
      coverPart: "ckc_bolt", coverLabel: "Mở khóa nòng",
      xrayParts: ["ckc_stock", "ckc_receiver"],
      boltPart: "ckc_bolt", boltAxis: "z", boltDir: -1, boltDist: 0.3,
      muzzle: [0, 0.05, 1.48], eject: [0.07, 0.14, 0.0],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.8, 1.35, 3.3], target: [0, 0, 0] },
        { key: "chamber", label: "Khóa nòng & Hộp đạn", pos: [0.95, 0.45, 0.25], target: [0, 0.04, 0] },
        { key: "gas", label: "Nòng súng & Lê gập", pos: [1.25, 0.3, 1.2], target: [0, 0.04, 0.85] }
      ]
    },
    rpk: {
      kind: "gun", title: "Nguyên lý bắn Trung liên RPK (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "semi", label: "Phát một" }, { id: "auto", label: "Liên thanh" }],
      maxAmmo: 40, unit: "viên", rackLabel: "Lên đạn (Pha 2)", fireLabel: "Bóp cò (Bắn)", reloadLabel: "Nạp hộp 40 viên",
      coverPart: "rpk_cover", coverLabel: "Mở nắp hộp khóa nòng",
      xrayParts: ["rpk_receiver", "rpk_cover"],
      boltPart: "rpk_cover", boltAxis: "z", boltDir: -1, boltDist: 0.18,
      muzzle: [0, 0.06, 1.72], eject: [0.09, 0.12, 0.05],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [3.0, 1.4, 3.5], target: [0, 0, 0] },
        { key: "chamber", label: "Hộp khóa nòng & Thước ngắm", pos: [1.0, 0.45, 0.25], target: [0, 0.06, 0] },
        { key: "gas", label: "Nòng dài & Chân hai càng", pos: [1.3, 0.25, 1.3], target: [0, -0.05, 0.85] }
      ]
    },
    k54: {
      kind: "gun", title: "Nguyên lý súng ngắn K54 (6 pha)",
      modes: [{ id: "safe", label: "Khóa búa" }, { id: "semi", label: "Phát một" }],
      maxAmmo: 8, unit: "viên", rackLabel: "Kéo thanh trượt", fireLabel: "Bóp cò (Bắn)", reloadLabel: "Thay hộp 8 viên",
      coverPart: "k54_slide", coverLabel: "Tháo khối khóa nòng",
      xrayParts: ["k54_frame", "k54_slide"],
      boltPart: "k54_slide", boltAxis: "z", boltDir: -1, boltDist: 0.26,
      muzzle: [0, 0.14, 0.72], eject: [0.06, 0.18, 0.05],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [1.9, 0.9, 2.2], target: [0, 0, 0] },
        { key: "chamber", label: "Thanh trượt & Búa đập", pos: [0.85, 0.35, -0.15], target: [0, 0.12, 0] },
        { key: "gas", label: "Nòng & Lò xo đẩy về", pos: [0.9, 0.25, 0.65], target: [0, 0.12, 0.25] }
      ]
    },
    k57: {
      kind: "gun", title: "Nguyên lý đại liên K57 (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "auto", label: "Liên thanh" }],
      maxAmmo: 250, unit: "viên", rackLabel: "Kéo tay lên đạn", fireLabel: "Bóp cò (Liên thanh)", reloadLabel: "Nạp băng 250v",
      coverPart: "k57_shield", coverLabel: "Gập lá chắn thép",
      xrayParts: ["k57_receiver", "k57_shield"],
      boltPart: "k57_receiver", boltAxis: "z", boltDir: -1, boltDist: 0.12,
      muzzle: [0, 0.24, 1.55], eject: [-0.08, 0.26, -0.1],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [3.0, 1.4, 3.4], target: [0, 0.1, 0] },
        { key: "chamber", label: "Hộp khóa nòng & Băng đạn", pos: [1.2, 0.6, -0.35], target: [0, 0.2, -0.2] },
        { key: "gas", label: "Nòng tản nhiệt & Giá súng", pos: [1.4, 0.4, 1.2], target: [0, 0.1, 0.6] }
      ]
    },
    pk127: {
      kind: "gun", title: "Nguyên lý súng máy 12,7 mm (6 pha)",
      modes: [{ id: "safe", label: "An toàn" }, { id: "auto", label: "Liên thanh" }],
      maxAmmo: 50, unit: "viên", rackLabel: "Lên đạn (Kéo cò)", fireLabel: "Bóp cò (12,7mm)", reloadLabel: "Nạp băng 50 viên",
      coverPart: "pk127_sight", coverLabel: "Gập kính ngắm PK",
      xrayParts: ["pk127_receiver"],
      boltPart: "pk127_receiver", boltAxis: "z", boltDir: -1, boltDist: 0.14,
      muzzle: [0, 0.35, 1.75], eject: [0.1, 0.35, -0.1],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [3.1, 1.45, 3.5], target: [0, 0.15, 0] },
        { key: "chamber", label: "Hộp khóa nòng & Tay nắm kép", pos: [1.1, 0.7, -0.45], target: [0, 0.3, -0.25] },
        { key: "gas", label: "Loa giảm giật & Giá 3 chân", pos: [1.4, 0.4, 1.3], target: [0, 0.2, 0.7] }
      ]
    },
    b41: {
      kind: "launcher", title: "Nguyên lý phóng đạn chống tăng B41",
      modes: [{ id: "safe", label: "Chốt an toàn" }, { id: "semi", label: "Sẵn sàng phóng" }],
      maxAmmo: 1, unit: "quả", rackLabel: "Lắp đạn & Mở búa", fireLabel: "Bóp cò phóng PG-7", reloadLabel: "Nạp đạn mới",
      coverPart: "b41_wood", coverLabel: "Mở ốp cách nhiệt",
      xrayParts: ["b41_tube"],
      projParts: ["b41_warhead", "b41_booster"],
      muzzle: [0, 0.05, 1.45], backblast: [0, 0.05, -1.25],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.9, 1.3, 3.2], target: [0, 0, 0.1] },
        { key: "chamber", label: "Kính ngắm PGO-7 & Tay cò", pos: [-1.05, 0.45, 0.3], target: [0, 0, 0.15] },
        { key: "gas", label: "Đầu đạn PG-7 & Loa phụt", pos: [1.4, 0.35, 1.3], target: [0, 0, 0.55] }
      ]
    },
    coi60: {
      kind: "mortar", title: "Nguyên lý thả đạn & Phóng Cối 60 mm",
      modes: [{ id: "safe", label: "Kiểm tra nòng" }, { id: "semi", label: "Sẵn sàng bắn" }],
      maxAmmo: 1, unit: "quả", rackLabel: "Đưa đạn vào miệng nòng", fireLabel: "Thả đạn (Phóng)", reloadLabel: "Chuẩn bị đạn mới",
      coverPart: "coi60_sight", coverLabel: "Tháo kính MP-41",
      xrayParts: ["coi60_tube"],
      projParts: ["coi60_ammo"],
      muzzle: [0, 0.95, 0.55],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.6, 1.35, 2.8], target: [0, 0.2, 0] },
        { key: "chamber", label: "Kính ngắm MP-41 & Giá 2 chân", pos: [-1.1, 0.7, 0.65], target: [0, 0.35, 0.2] },
        { key: "gas", label: "Miệng nòng & Đạn cối", pos: [1.1, 1.15, 1.0], target: [0, 0.65, 0.35] }
      ]
    },
    uav_jammer: {
      kind: "jammer", title: "Nguyên lý phát sóng chế áp Flycam/UAV",
      modes: [{ id: "safe", label: "Khóa nguồn" }, { id: "auto", label: "Chế áp 2.4/5.8GHz" }],
      maxAmmo: 100, unit: "% pin", rackLabel: "Kiểm tra pin & Băng tần", fireLabel: "Phát sóng chế áp", reloadLabel: "Sạc đầy pin",
      coverPart: "uav_battery", coverLabel: "Tháo khối pin rời",
      xrayParts: ["uav_body", "uav_emitter"],
      muzzle: [0, 0.04, 1.2],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.6, 1.2, 2.9], target: [0, 0, 0] },
        { key: "chamber", label: "Khối phát nhiễu & Kính ngắm", pos: [0.95, 0.45, 0.25], target: [0, 0.05, 0.1] },
        { key: "gas", label: "Cụm ăng-ten định hướng", pos: [1.1, 0.35, 1.25], target: [0, 0.02, 0.75] }
      ]
    },
    luudan_f1: {
      kind: "grenade", title: "Nguyên lý nổ chậm Lựu đạn F1 (3,2–4s)",
      modes: [{ id: "safe", label: "Cài chốt an toàn" }, { id: "semi", label: "Rút chốt sẵn sàng" }],
      maxAmmo: 1, unit: "quả", rackLabel: "Rút chốt an toàn", fireLabel: "Buông mỏ vịt (Kích nổ)", reloadLabel: "Phục hồi nguyên trạng",
      coverPart: "f1_body", coverLabel: "Mở nửa vỏ gang",
      xrayParts: ["f1_body"],
      muzzle: [0, 0.1, 0],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [1.9, 0.9, 2.2], target: [0, 0, 0] },
        { key: "chamber", label: "Ngòi nổ, Kíp & Thuốc TNT", pos: [0.95, 0.35, 0.95], target: [0, 0.05, 0] },
        { key: "gas", label: "Chốt an toàn & Mỏ vịt", pos: [0.85, 0.65, 0.9], target: [0, 0.35, 0] }
      ]
    },
    bocpha: {
      kind: "charge", title: "Nguyên lý điểm hỏa Bọc phá",
      modes: [{ id: "safe", label: "Chưa lắp kíp" }, { id: "semi", label: "Đã lắp kíp & nụ xùy" }],
      maxAmmo: 1, unit: "lượng nổ", rackLabel: "Lắp kíp & Nụ xùy", fireLabel: "Giật nụ xùy (Kích nổ)", reloadLabel: "Đặt lại lượng nổ",
      coverPart: "bp_tube", coverLabel: "Tách ống bọc phá",
      xrayParts: ["bp_charge", "bp_tube"],
      muzzle: [0, 0.1, 0],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.6, 1.2, 2.9], target: [0, 0, 0] },
        { key: "chamber", label: "Kíp số 8 & Dây cháy chậm", pos: [0.9, 0.55, 0.85], target: [0, 0.15, 0] },
        { key: "gas", label: "Khối TNT & Ống bọc phá", pos: [1.5, 0.4, 1.4], target: [0, -0.1, 0.2] }
      ]
    },
    min_chongtang: {
      kind: "mine", title: "Nguyên lý kích nổ Mìn chống tăng & ĐH",
      modes: [{ id: "safe", label: "Khóa bảo hiểm" }, { id: "semi", label: "Bố trí chiến đấu" }],
      maxAmmo: 1, unit: "quả", rackLabel: "Mở chốt ngòi MV-5", fireLabel: "Tác động lực đè (Nổ)", reloadLabel: "Đặt lại mìn",
      coverPart: "min_body", coverLabel: "Mở nắp vỏ mìn",
      xrayParts: ["min_body"],
      muzzle: [0, 0.15, 0],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.4, 1.2, 2.6], target: [0, 0, 0] },
        { key: "chamber", label: "Ngòi đè nổ MV-5 & TNT", pos: [1.0, 0.6, 0.95], target: [0, 0.1, 0] },
        { key: "gas", label: "Mìn định hướng ĐH", pos: [1.2, 0.4, 1.3], target: [0, 0.05, 0.5] }
      ]
    },
    bom_pha: {
      kind: "bomb", title: "Nguyên lý cắt bom & Ngòi nổ Bom FAB-250",
      modes: [{ id: "safe", label: "Treo trên giá" }, { id: "semi", label: "Cắt bom (Mở chong chóng)" }],
      maxAmmo: 1, unit: "quả", rackLabel: "Cắt bom & Quay chong chóng", fireLabel: "Chạm mục tiêu (Kích nổ)", reloadLabel: "Treo lại bom",
      coverPart: "bom_body", coverLabel: "Mở vỏ thân bom",
      xrayParts: ["bom_body"],
      muzzle: [0, 0, 0.65],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [2.7, 1.25, 3.0], target: [0, 0, 0] },
        { key: "chamber", label: "Ngòi nổ đầu & Móc treo", pos: [1.0, 0.5, 1.05], target: [0, 0, 0.4] },
        { key: "gas", label: "Cụm cánh đuôi ổn định", pos: [1.2, 0.45, -1.2], target: [0, 0, -0.5] }
      ]
    },
    t54: {
      kind: "tank", title: "Mô phỏng Tác chiến Xe tăng T-54 / T-55",
      modes: [{ id: "safe", label: "Hành quân (Khóa pháo)" }, { id: "semi", label: "Quay tháp & Bắn 100mm" }, { id: "auto", label: "Bắn PK 12,7mm nóc" }],
      maxAmmo: 34, unit: "viên 100mm", rackLabel: "Quay tháp pháo & Nạp đạn", fireLabel: "Khai hỏa!", reloadLabel: "Bổ sung cơ số",
      coverPart: "t54_engine", coverLabel: "Mở nắp khoang động cơ",
      xrayParts: ["t54_hull", "t54_turret"],
      muzzle: [0, 0.36, 1.85], mgMuzzle: [0.22, 0.65, 0.55],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [3.2, 1.5, 3.5], target: [0, 0.1, 0] },
        { key: "chamber", label: "Tháp pháo & Pháo 100mm", pos: [1.4, 0.85, 1.25], target: [0, 0.35, 0.4] },
        { key: "gas", label: "Khoang động cơ V-55", pos: [-1.4, 0.9, -1.5], target: [0, 0.15, -0.7] }
      ]
    },
    su30: {
      kind: "jet", title: "Mô phỏng Bay & Công kích Su-30MK2",
      modes: [{ id: "safe", label: "Đỗ sân đỗ (Tắt máy)" }, { id: "semi", label: "Phóng vũ khí từ cánh" }, { id: "auto", label: "Đốt tăng lực AL-31FP" }],
      maxAmmo: 8, unit: "tên lửa", rackLabel: "Mở khóa vũ khí & Đốt tăng lực", fireLabel: "Phóng tên lửa!", reloadLabel: "Treo lại giá cánh",
      coverPart: "su30_canopy", coverLabel: "Mở vòm kính buồng lái",
      xrayParts: ["su30_fuselage"],
      muzzle: [0.65, -0.05, 0.35],
      cameras: [
        { key: "overview", label: "Toàn cảnh", pos: [3.2, 1.45, 3.4], target: [0, 0.05, 0] },
        { key: "chamber", label: "Buồng lái 2 phi công", pos: [1.05, 0.65, 1.15], target: [0, 0.2, 0.45] },
        { key: "gas", label: "2 Động cơ phản lực AL-31FP", pos: [1.25, 0.5, -1.8], target: [0, 0.0, -0.85] }
      ]
    }
  };

  function getActiveSimConfig() {
    return SIM_CONFIGS[currentWeaponId] || SIM_CONFIGS.ak47;
  }

  const simState = {
    mode: "semi",
    speed: 1.0,
    paused: false,
    ammo: 30,
    chamberLoaded: true,
    coverOpen: false,
    xrayOn: false,
    firing: false,
    holdingFire: false,
    phase: 0,
    phaseText: "Sẵn sàng (Pha 1: Chọn chế độ)",
    rackAnim: 0,
    turretAngle: 0
  };

  function getPartEntry(partId) {
    return partEntries.find((p) => p.id === partId) || null;
  }

  function notifySim() {
    if (simListener) {
      const cfg = getActiveSimConfig();
      simListener({
        mode: simState.mode,
        speed: simState.speed,
        paused: simState.paused,
        ammo: simState.ammo,
        maxAmmo: cfg.maxAmmo,
        unit: cfg.unit,
        coverOpen: simState.coverOpen,
        xrayOn: simState.xrayOn,
        phaseNum: simState.phaseNum || 1,
        phaseText: simState.phaseText,
        config: cfg
      });
    }
  }

  function resetSimEffects() {
    if (simFxGroup && simFxGroup.parent) {
      simFxGroup.parent.remove(simFxGroup);
      disposeObject3D(simFxGroup);
    }
    simFxGroup = null;
    simCasings = [];
    simProjectiles = [];
    simWaves = [];
  }

  function ensureFxGroup() {
    if (!simFxGroup && weaponRoot) {
      simFxGroup = new THREE.Group();
      weaponRoot.add(simFxGroup);
    }
    return simFxGroup;
  }

  function initSimForWeapon(wId) {
    resetSimEffects();
    const cfg = getActiveSimConfig();
    simState.mode = cfg.modes[1] ? cfg.modes[1].id : cfg.modes[0].id;
    simState.speed = 1.0;
    simState.paused = false;
    simState.ammo = cfg.maxAmmo;
    simState.chamberLoaded = true;
    simState.coverOpen = false;
    simState.xrayOn = false;
    simState.firing = false;
    simState.holdingFire = false;
    simState.phase = 0;
    simState.rackAnim = 0;
    simState.turretAngle = 0;
    simState.phaseText = "Sẵn sàng (" + cfg.title + ")";
    notifySim();
  }

  function setSimModeInternal(m) {
    const cfg = getActiveSimConfig();
    simState.mode = m;
    simState.phaseNum = 1;
    const found = cfg.modes.find((x) => x.id === m);
    simState.phaseText = "Pha 1: " + (found ? found.label : m);
    if (weaponRoot) {
      const sel = weaponRoot.getObjectByName("ak_selector");
      if (sel) {
        sel.rotation.x = m === "safe" ? -0.10 : (m === "auto" ? 0.10 : 0.24);
      }
    }
    if (cfg.kind === "jet" && m === "auto") {
      simState.phaseText = "Động cơ AL-31FP đang đốt tăng lực toàn phần!";
    } else if (cfg.kind === "jammer" && m === "auto") {
      simState.phaseText = "Sẵn sàng phát sóng chế áp 2.4 / 5.8 GHz";
    }
    notifySim();
  }

  function toggleCoverInternal() {
    const cfg = getActiveSimConfig();
    simState.coverOpen = !simState.coverOpen;
    const entry = cfg.coverPart ? getPartEntry(cfg.coverPart) : null;
    if (entry) {
      entry.group.visible = !simState.coverOpen;
    }
    simState.phaseText = simState.coverOpen ? ("Đã mở: " + cfg.coverLabel) : "Đã đóng lại vị trí ban đầu";
    notifySim();
  }

  function toggleXRayInternal() {
    const cfg = getActiveSimConfig();
    simState.xrayOn = !simState.xrayOn;
    (cfg.xrayParts || []).forEach((pid) => {
      const entry = getPartEntry(pid);
      if (!entry) return;
      entry.group.traverse((obj) => {
        if (obj.isMesh && obj.material) {
          obj.material.transparent = simState.xrayOn;
          obj.material.opacity = simState.xrayOn ? 0.28 : 1.0;
          obj.material.needsUpdate = true;
        }
      });
    });
    simState.phaseText = simState.xrayOn ? "Đang bật X-Ray nhìn xuyên chi tiết bên trong" : "Đã tắt chế độ X-Ray";
    notifySim();
  }

  function rackSimInternal() {
    const cfg = getActiveSimConfig();
    simState.rackAnim = 1.0;
    simState.phaseNum = 2;
    simState.chamberLoaded = simState.ammo > 0;
    if (cfg.kind === "tank") {
      simState.turretAngle = simState.turretAngle === 0 ? 0.45 : 0;
    }
    simState.phaseText = "Pha 2: " + cfg.rackLabel + " — Nạp đạn vào buồng, búa đập mắc lẫy";
    notifySim();
  }

  function applyDisassemblyStepInternal(stepIdx, totalSteps) {
    const s = Math.max(0, Number(stepIdx) || 0);
    const tot = Math.max(1, Number(totalSteps) || 1);
    if (currentWeaponId === "ak47") {
      // Hoạt ảnh tháo lắp 7 bước chuẩn Quân đội cho AK-47
      const stepMap = {
        ak_magazine: s >= 1 ? 1.0 : 0,
        ak_stock: s === 2 ? 0.35 : 0,
        ak_barrel: s === 3 ? 0.35 : 0,
        ak_cover: s >= 4 ? 1.0 : 0,
        ak_bolt: s >= 6 ? 1.0 : (s === 5 ? 0.45 : 0),
        ak_handguard: s >= 7 ? 1.0 : 0
      };
      const focusPart = ["", "ak_magazine", "ak_stock", "ak_barrel", "ak_cover", "ak_bolt", "ak_bolt", "ak_handguard"][s] || null;
      partEntries.forEach((entry) => {
        const f = stepMap[entry.id] || 0;
        entry.group.position.copy(entry.basePos).addScaledVector(entry.explodeVec, f);
      });
      selectedPartId = focusPart;
      applyHighlight();
      return;
    }
    // Các vũ khí/xe/máy bay khác: đồng bộ thanh tách lớp mượt theo bước
    const pct = Math.round((s / tot) * 100);
    explodeFactor = pct / 100;
    partEntries.forEach((entry) => {
      entry.group.position.copy(entry.basePos).addScaledVector(entry.explodeVec, explodeFactor);
    });
  }

  function reloadSimInternal() {
    const cfg = getActiveSimConfig();
    simState.ammo = cfg.maxAmmo;
    simState.chamberLoaded = true;
    simState.firing = false;
    simState.phase = 0;
    // Khôi phục vị trí các bộ phận về basePos + explodeFactor
    partEntries.forEach((entry) => {
      entry.group.visible = !(simState.coverOpen && entry.id === cfg.coverPart);
      entry.group.rotation.set(0, 0, 0);
      entry.group.position.copy(entry.basePos).addScaledVector(entry.explodeVec, explodeFactor);
    });
    simState.phaseText = "Đã nạp lại (" + cfg.maxAmmo + " " + cfg.unit + ")";
    notifySim();
  }

  function spawnFlash(pos, colorHex, radius) {
    const fx = ensureFxGroup();
    if (!fx) return;
    const mesh = new THREE.Mesh(
      new THREE.SphereGeometry(radius || 0.14, 10, 10),
      new THREE.MeshBasicMaterial({ color: colorHex || 0xfde047, transparent: true, opacity: 0.95 })
    );
    mesh.position.set(pos[0], pos[1], pos[2]);
    mesh.userData = { life: 0.25, maxLife: 0.25, grow: 2.2 };
    fx.add(mesh);
    simWaves.push(mesh);
  }

  function spawnCasing(pos) {
    const fx = ensureFxGroup();
    if (!fx) return;
    const c = new THREE.Mesh(
      new THREE.CylinderGeometry(0.014, 0.014, 0.075, 8),
      MAT.brass.clone()
    );
    c.position.set(pos[0], pos[1], pos[2]);
    c.userData = {
      vel: new THREE.Vector3(0.9 + Math.random() * 0.4, 1.3 + Math.random() * 0.5, -0.2 + Math.random() * 0.3),
      rot: new THREE.Vector3(8, 6, 10),
      life: 1.5
    };
    fx.add(c);
    simCasings.push(c);
  }

  function spawnProjectile(pos, dirVec, colorHex, sizeVec) {
    const fx = ensureFxGroup();
    if (!fx) return;
    const p = new THREE.Mesh(
      new THREE.CylinderGeometry(sizeVec[0], sizeVec[1], sizeVec[2], 10),
      new THREE.MeshStandardMaterial({ color: colorHex || 0xfacc15, emissive: colorHex || 0xea580c, emissiveIntensity: 0.6 })
    );
    p.rotation.x = Math.PI / 2;
    p.position.set(pos[0], pos[1], pos[2]);
    p.userData = { vel: dirVec.clone(), life: 1.8 };
    fx.add(p);
    simProjectiles.push(p);
  }

  function spawnWaveRing(pos) {
    const fx = ensureFxGroup();
    if (!fx) return;
    const ring = new THREE.Mesh(
      new THREE.TorusGeometry(0.14, 0.018, 8, 24),
      new THREE.MeshBasicMaterial({ color: 0x38bdf8, transparent: true, opacity: 0.9 })
    );
    ring.position.set(pos[0], pos[1], pos[2]);
    ring.userData = { life: 0.85, maxLife: 0.85, grow: 4.5, moveZ: 2.2 };
    fx.add(ring);
    simWaves.push(ring);
  }

  function triggerSimInternal(hold) {
    const cfg = getActiveSimConfig();
    if (hold) simState.holdingFire = true;
    if (simState.mode === "safe") {
      simState.phaseText = "Đang ở chế độ An toàn / Khóa — Chuyển chế độ trước!";
      notifySim();
      return;
    }
    if (simState.firing || simState.ammo <= 0 || !simState.chamberLoaded) {
      if (simState.ammo <= 0) {
        simState.phaseText = "Đã hết cơ số — Bấm Nạp lại để tiếp tục!";
        notifySim();
      }
      return;
    }
    simState.firing = true;
    simState.phase = 0;
    simState.ammo = Math.max(0, simState.ammo - (cfg.kind === "jammer" ? 5 : 1));

    if (cfg.kind === "gun") {
      simState.phaseNum = 3;
      spawnFlash(cfg.muzzle, 0xfde047, 0.14);
      spawnProjectile(cfg.muzzle, new THREE.Vector3(0, 0, 8.5), 0xd97706, [0.012, 0.012, 0.08]);
      if (currentWeaponId === "ak47") {
        spawnFlash([0, 0.12, 0.98], 0xf97316, 0.085); // Chớp khí trích tại lỗ trích khí
      }
      if (cfg.eject) spawnCasing(cfg.eject);
      simState.phaseText = "Pha 3–4: Búa đập kim hỏa → Phát hỏa, đầu đạn bay & trích khí đẩy thoi";
    } else if (cfg.kind === "launcher") {
      spawnFlash(cfg.muzzle, 0xf97316, 0.22);
      if (cfg.backblast) spawnFlash(cfg.backblast, 0xfef08a, 0.28);
      spawnProjectile(cfg.muzzle, new THREE.Vector3(0, 0.15, 5.5), 0x3f6212, [0.06, 0.04, 0.35]);
      simState.phaseText = "Đạn PG-7 phóng về mục tiêu • Luồng phụt phản lực phía sau!";
    } else if (cfg.kind === "mortar") {
      spawnFlash(cfg.muzzle, 0xf97316, 0.2);
      spawnProjectile(cfg.muzzle, new THREE.Vector3(0, 4.5, 1.8), 0x9ca3af, [0.06, 0.06, 0.25]);
      simState.phaseText = "Đạn cối chạm kim hỏa đáy nòng → phóng theo quỹ đạo cầu vồng!";
    } else if (cfg.kind === "jammer") {
      spawnWaveRing(cfg.muzzle);
      simState.phaseText = "Đang phát chùm sóng điện từ định hướng chế áp UAV!";
    } else if (cfg.kind === "grenade" || cfg.kind === "charge" || cfg.kind === "mine" || cfg.kind === "bomb") {
      simState.phaseText = "Pha 3: Ngòi / dây cháy chậm đang kích hoạt...";
    } else if (cfg.kind === "tank") {
      if (simState.mode === "auto" && cfg.mgMuzzle) {
        spawnFlash(cfg.mgMuzzle, 0xfde047, 0.12);
        simState.phaseText = "Súng máy phòng không 12,7mm trên nóc đang khai hỏa!";
      } else {
        spawnFlash(cfg.muzzle, 0xf97316, 0.32);
        spawnProjectile(cfg.muzzle, new THREE.Vector3(0, 0.05, 7.0), 0xfacc15, [0.05, 0.05, 0.4]);
        simState.phaseText = "Pháo chính 100mm D-10T2S khai hỏa & lùi nòng giảm giật!";
      }
    } else if (cfg.kind === "jet") {
      spawnFlash([0.65, -0.05, 0.35], 0xfde047, 0.18);
      spawnProjectile([0.65, -0.05, 0.35], new THREE.Vector3(0, -0.1, 6.5), 0xe2e8f0, [0.04, 0.04, 0.55]);
      spawnProjectile([-0.65, -0.05, 0.35], new THREE.Vector3(0, -0.1, 6.5), 0xe2e8f0, [0.04, 0.04, 0.55]);
      simState.phaseText = "Phóng cặp tên lửa không đối không từ giá treo cánh Su-30MK2!";
    }
    notifySim();
  }

  function applyCameraPreset(key) {
    const cfg = getActiveSimConfig();
    const found = (cfg.cameras || []).find((c) => c.key === key) || (cfg.cameras && cfg.cameras[0]);
    if (!found) return;
    camera.position.set(found.pos[0], found.pos[1], found.pos[2]);
    controls.target.set(found.target[0], found.target[1], found.target[2]);
    controls.update();
  }

  function stepSim(rawDt) {
    if (!weaponRoot || simState.paused) return;
    const dt = rawDt * simState.speed;
    const cfg = getActiveSimConfig();

    // Lên đạn kéo lùi nhẹ
    if (simState.rackAnim > 0) {
      simState.rackAnim = Math.max(0, simState.rackAnim - dt * 2.4);
      const bEntry = cfg.boltPart ? getPartEntry(cfg.boltPart) : null;
      if (bEntry) {
        const pull = Math.sin(simState.rackAnim * Math.PI) * (cfg.boltDist || 0.3);
        bEntry.group.position.copy(bEntry.basePos).addScaledVector(bEntry.explodeVec, explodeFactor);
        bEntry.group.position[cfg.boltAxis || "z"] += (cfg.boltDir || -1) * pull;
      }
    }

    // Xe tăng quay tháp pháo mượt
    if (cfg.kind === "tank") {
      const turret = getPartEntry("t54_turret");
      const gun = getPartEntry("t54_gun");
      const mg = getPartEntry("t54_mg");
      const curY = turret ? turret.group.rotation.y : 0;
      const nextY = curY + (simState.turretAngle - curY) * Math.min(1, dt * 3.5);
      if (turret) turret.group.rotation.y = nextY;
      if (gun) gun.group.rotation.y = nextY;
      if (mg) mg.group.rotation.y = nextY;
    }

    // Máy bay đốt tăng lực khi chọn chế độ auto
    if (cfg.kind === "jet" && simState.mode === "auto" && Math.random() < dt * 12) {
      spawnFlash([0.18, -0.04, -1.25], 0x38bdf8, 0.12);
      spawnFlash([-0.18, -0.04, -1.25], 0x38bdf8, 0.12);
    }

    // Xử lý chu trình 6 pha khi đang firing
    if (simState.firing) {
      simState.phase += dt * 3.2;
      const p = simState.phase;

      if (cfg.kind === "gun" && cfg.boltPart) {
        const bEntry = getPartEntry(cfg.boltPart);
        const recoilSin = Math.sin(Math.min(1, p) * Math.PI);
        if (bEntry) {
          const recoil = recoilSin * (cfg.boltDist || 0.32);
          bEntry.group.position.copy(bEntry.basePos).addScaledVector(bEntry.explodeVec, explodeFactor);
          bEntry.group.position[cfg.boltAxis || "z"] += (cfg.boltDir || -1) * recoil;
        }
        // Nén lò xo đẩy về, xoay búa đập & bóp cò trực quan
        const spr = weaponRoot.getObjectByName("ak_spring_group");
        if (spr) spr.scale.z = Math.max(0.32, 1 - recoilSin * 0.65);
        const ham = weaponRoot.getObjectByName("ak_hammer");
        if (ham) ham.rotation.x = p < 0.25 ? -0.35 : (0.55 * Math.min(1, (p - 0.25) / 0.4));
        const trg = weaponRoot.getObjectByName("ak_trig_blade");
        if (trg) trg.rotation.x = p < 0.4 ? 0.58 : 0.28;

        if (p >= 0.22 && p < 0.45 && simState.phaseNum !== 4) {
          simState.phaseNum = 4;
          simState.phaseText = "Pha 4: Đầu đạn qua lỗ trích khí → khí thuốc đẩy piston lùi";
          notifySim();
        } else if (p >= 0.45 && p < 0.75 && simState.phaseNum !== 5) {
          simState.phaseNum = 5;
          simState.phaseText = "Pha 5: Khóa nòng lùi, hất vỏ đạn, nén lò xo & đè búa đập";
          notifySim();
        } else if (p >= 0.75 && p < 1.0 && simState.phaseNum !== 6) {
          simState.phaseNum = 6;
          simState.phaseText = "Pha 6: Lò xo đẩy về giãn ra đẩy viên đạn mới vào buồng & khóa nòng";
          notifySim();
        }
      } else if (cfg.kind === "tank" && simState.mode !== "auto") {
        const gun = getPartEntry("t54_gun");
        if (gun) {
          const r = Math.sin(Math.min(1, p) * Math.PI) * 0.28;
          gun.group.position.copy(gun.basePos).addScaledVector(gun.explodeVec, explodeFactor);
          gun.group.position.z -= r;
        }
      } else if (cfg.kind === "launcher" || cfg.kind === "mortar") {
        (cfg.projParts || []).forEach((pid) => {
          const pe = getPartEntry(pid);
          if (pe) pe.group.visible = p > 0.9;
        });
      } else if (cfg.kind === "grenade" || cfg.kind === "charge" || cfg.kind === "mine" || cfg.kind === "bomb") {
        if (p > 0.55 && p < 0.7) {
          spawnFlash(cfg.muzzle, 0xef4444, 0.55);
          simState.phaseText = "Pha cuối: Kích nổ hoàn toàn! Bấm Nạp lại để thực hành lại.";
          notifySim();
        }
      } else if (cfg.kind === "jammer" && Math.floor(p * 4) > Math.floor((p - dt * 3.2) * 4)) {
        spawnWaveRing(cfg.muzzle);
      }

      if (p >= 1.0) {
        simState.firing = false;
        simState.phase = 0;
        if (cfg.boltPart) {
          const bEntry = getPartEntry(cfg.boltPart);
          if (bEntry) bEntry.group.position.copy(bEntry.basePos).addScaledVector(bEntry.explodeVec, explodeFactor);
        }
        const sprR = weaponRoot.getObjectByName("ak_spring_group");
        if (sprR) sprR.scale.z = 1;
        const hamR = weaponRoot.getObjectByName("ak_hammer");
        if (hamR) hamR.rotation.x = 0.55;
        const trgR = weaponRoot.getObjectByName("ak_trig_blade");
        if (trgR) trgR.rotation.x = 0.28;
        if (cfg.kind === "tank") {
          const gun = getPartEntry("t54_gun");
          if (gun) gun.group.position.copy(gun.basePos).addScaledVector(gun.explodeVec, explodeFactor);
        }
        if (simState.mode === "auto" && simState.holdingFire && simState.ammo > 0) {
          triggerSimInternal(true);
        } else {
          simState.phaseText = simState.ammo > 0 ? "Hoàn tất chu trình — Sẵn sàng phát tiếp theo" : "Hết cơ số — Bấm Nạp lại";
          notifySim();
        }
      }
    }

    // Cập nhật vỏ đạn rơi
    for (let i = simCasings.length - 1; i >= 0; i--) {
      const c = simCasings[i];
      c.position.addScaledVector(c.userData.vel, dt);
      c.userData.vel.y -= 4.8 * dt;
      c.rotation.x += c.userData.rot.x * dt;
      c.rotation.z += c.userData.rot.z * dt;
      c.userData.life -= dt;
      if (c.userData.life <= 0 || c.position.y < -1.2) {
        if (c.parent) c.parent.remove(c);
        simCasings.splice(i, 1);
      }
    }

    // Cập nhật đạn/tên lửa bay
    for (let i = simProjectiles.length - 1; i >= 0; i--) {
      const pr = simProjectiles[i];
      pr.position.addScaledVector(pr.userData.vel, dt);
      pr.userData.life -= dt;
      if (pr.userData.life <= 0) {
        if (pr.parent) pr.parent.remove(pr);
        simProjectiles.splice(i, 1);
      }
    }

    // Cập nhật chớp lửa & sóng chế áp
    for (let i = simWaves.length - 1; i >= 0; i--) {
      const w = simWaves[i];
      w.userData.life -= dt;
      const t = 1 - Math.max(0, w.userData.life / w.userData.maxLife);
      const s = 1 + t * (w.userData.grow || 2);
      w.scale.set(s, s, s);
      if (w.userData.moveZ) w.position.z += w.userData.moveZ * dt;
      if (w.material) w.material.opacity = Math.max(0, 1 - t);
      if (w.userData.life <= 0) {
        if (w.parent) w.parent.remove(w);
        simWaves.splice(i, 1);
      }
    }
  }
})();
