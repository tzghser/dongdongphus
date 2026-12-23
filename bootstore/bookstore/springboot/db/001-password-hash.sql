-- Optional: current bookstore.sql already uses VARCHAR(255); execute only for older schemas.
ALTER TABLE `user` MODIFY COLUMN `password` VARCHAR(255) NOT NULL;
ALTER TABLE `admin` MODIFY COLUMN `password` VARCHAR(255) NOT NULL;
