create table if not exists users (
  id bigint primary key auto_increment,
  username varchar(64) not null unique,
  password_hash varchar(255) not null,
  created_at timestamp not null default current_timestamp
);

create table if not exists prompt_history (
  id bigint primary key auto_increment,
  user_id bigint not null,
  target_provider varchar(32) not null,
  optimization_mode varchar(16) not null default 'CODING',
  raw_prompt longtext not null,
  final_prompt longtext not null,
  optimization_meta varchar(2000) null,
  created_at timestamp not null default current_timestamp,
  constraint fk_prompt_history_user foreign key (user_id) references users(id)
);

set @has_optimization_mode := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'prompt_history'
    and column_name = 'optimization_mode'
);

set @sql := if(
  @has_optimization_mode = 0,
  'alter table prompt_history add column optimization_mode varchar(16) not null default ''CODING'' after target_provider',
  'select 1'
);

prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @has_raw_prompt := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'prompt_history'
    and column_name = 'raw_prompt'
);

set @sql := if(
  @has_raw_prompt = 0,
  'alter table prompt_history add column raw_prompt longtext not null after optimization_mode',
  'select 1'
);

prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @has_optimization_meta := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'prompt_history'
    and column_name = 'optimization_meta'
);

set @sql := if(
  @has_optimization_meta = 0,
  'alter table prompt_history add column optimization_meta varchar(2000) null after final_prompt',
  'select 1'
);

prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;
