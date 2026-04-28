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
  final_prompt longtext not null,
  created_at timestamp not null default current_timestamp,
  constraint fk_prompt_history_user foreign key (user_id) references users(id)
);
