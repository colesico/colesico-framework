create table if not exists a_values(
  akey numeric,
  avalue  varchar(32)
);
merge into a_values key(akey) values( 1, 'a-value' );
