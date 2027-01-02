-- What a file is for, such as a service photo. It decides the folder in the bucket.
alter table media_file add column purpose varchar not null;
