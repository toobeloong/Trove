-- 电子衣橱 WardrobeApp 云端表结构（Supabase / PostgreSQL）
-- 只创建 wardrobe_ 前缀的新表，不会修改或删除 StarTask 的任何表。

create table if not exists public.wardrobe_items (
    id text primary key,
    user_id uuid not null default auth.uid(),
    name text not null,
    category text not null default '上装',
    color text not null default '',
    season text not null default '四季',
    brand text not null default '',
    size text not null default '',
    price double precision not null default 0,
    image_path text,
    notes text not null default '',
    favorite boolean not null default false,
    status text not null default '在穿',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    device_id text
);

create table if not exists public.wardrobe_outfits (
    id text primary key,
    user_id uuid not null default auth.uid(),
    name text not null,
    item_ids text not null default '',
    occasion text not null default '日常',
    season text not null default '四季',
    image_path text,
    notes text not null default '',
    worn_count integer not null default 0,
    last_worn_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    device_id text
);

create table if not exists public.wardrobe_wear_logs (
    id text primary key,
    user_id uuid not null default auth.uid(),
    outfit_id text,
    item_ids text not null default '',
    worn_on text not null,
    occasion text not null default '',
    notes text not null default '',
    created_at timestamptz not null default now(),
    device_id text
);

create index if not exists wardrobe_items_user_updated_idx
    on public.wardrobe_items (user_id, updated_at);
create index if not exists wardrobe_outfits_user_updated_idx
    on public.wardrobe_outfits (user_id, updated_at);
create index if not exists wardrobe_wear_logs_user_created_idx
    on public.wardrobe_wear_logs (user_id, created_at);

alter table public.wardrobe_items enable row level security;
alter table public.wardrobe_outfits enable row level security;
alter table public.wardrobe_wear_logs enable row level security;

drop policy if exists "wardrobe_items_owner" on public.wardrobe_items;
create policy "wardrobe_items_owner" on public.wardrobe_items
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "wardrobe_outfits_owner" on public.wardrobe_outfits;
create policy "wardrobe_outfits_owner" on public.wardrobe_outfits
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "wardrobe_wear_logs_owner" on public.wardrobe_wear_logs;
create policy "wardrobe_wear_logs_owner" on public.wardrobe_wear_logs
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
