create table if not exists b_values(
  bkey numeric,
  bvalue  varchar(32)
);
merge into b_values key(bkey) values( 2, 'b-value' );
