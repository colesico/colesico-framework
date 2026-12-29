create table if not exists avalues(
  akey numeric,
  avalue  varchar(32)
);
merge into avalues key(akey) values( 2, 'b-value' );
