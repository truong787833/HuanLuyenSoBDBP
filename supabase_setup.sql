-- Chạy 1 lần trong Supabase SQL Editor (Dashboard -> SQL Editor -> New query -> Run)

-- 1. Bảng lưu trạng thái đồng bộ từ App Admin
create table if not exists public.huanluyen_sync_state (
  id text primary key default 'default',
  access_code_hash text not null default '',
  saban_json jsonb not null default '{"scenarios":[]}'::jsonb,
  chambia_json jsonb not null default '{"soldiers":[],"sessions":[]}'::jsonb,
  weapons_3d_json jsonb not null default '[]'::jsonb,
  library_json jsonb not null default '[]'::jsonb,
  updated_at timestamptz not null default now()
);

alter table public.huanluyen_sync_state enable row level security;

-- Cho phép Web Online đọc dữ liệu và App Admin (dùng anon key hoặc service key) ghi/cập nhật
drop policy if exists "Allow public read sync" on public.huanluyen_sync_state;
create policy "Allow public read sync"
  on public.huanluyen_sync_state for select
  using (true);

drop policy if exists "Allow app upsert sync" on public.huanluyen_sync_state;
create policy "Allow app upsert sync"
  on public.huanluyen_sync_state for all
  using (true)
  with check (true);

-- 2. Bucket lưu ảnh bản đồ Sa bàn, mô hình .glb và tài liệu học liệu
insert into storage.buckets (id, name, public)
values ('huanluyen-assets', 'huanluyen-assets', true)
on conflict (id) do update set public = true;

drop policy if exists "Public read huanluyen assets" on storage.objects;
create policy "Public read huanluyen assets"
  on storage.objects for select
  using (bucket_id = 'huanluyen-assets');

drop policy if exists "Allow upload huanluyen assets" on storage.objects;
create policy "Allow upload huanluyen assets"
  on storage.objects for insert
  with check (bucket_id = 'huanluyen-assets');

drop policy if exists "Allow update huanluyen assets" on storage.objects;
create policy "Allow update huanluyen assets"
  on storage.objects for update
  using (bucket_id = 'huanluyen-assets');

-- 3. Bảng quản lý tài khoản các đơn vị (App Chủ cấp tài khoản / reset mật khẩu; App Đơn Vị tự đổi mật khẩu qua hash)
create table if not exists public.training_units (
  unit_id text primary key,
  unit_name text not null,
  password_salt text not null,
  password_hash text not null,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.training_units enable row level security;

drop policy if exists "Allow app access training_units" on public.training_units;
create policy "Allow app access training_units"
  on public.training_units for all
  using (true)
  with check (true);
