create table if not exists v_users(
    id numeric,
    name varchar(16),
    h_phone varchar(16),
    h_email varchar(16),
    h_address varchar(16),
    w_phone varchar(16),
    w_email varchar(16),
    w_address varchar(16),
    extra_email varchar(16),
    extra_address varchar(16)
);
merge into v_users key(id) values( 1, 'Ivan','', '','','','','w-address','extra@email','extra-address');

create table if not exists r_users(
    user_id numeric,
    user_name varchar(16),
    h_mobile_number varchar(16),
    h_post_addr varchar(16),
    w_phone varchar(16),
    w_location varchar(16)
);
merge into r_users key(user_id) values( 1, 'Ivan','', 'Moscow 1','+7888999000','Russia');

create table if not exists j_users(
    id numeric,
    name varchar(16)
);
merge into j_users key(id) values( 1, 'Ivan');

create table if not exists j_contacts(
    id numeric,
    phone varchar(16),
    email varchar(16)
);
merge into j_contacts key(id) values( 1, '+7888999000','email@domain.ru');
