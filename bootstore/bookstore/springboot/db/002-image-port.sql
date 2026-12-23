-- Only updates old image URL prefixes; does not recreate tables or replace business data.
-- Run in the currently configured remote database java_1_12.
START TRANSACTION;
UPDATE `admin` SET `avatar` = REPLACE(`avatar`, 'http://localhost:9091/files/download/', 'http://localhost:22223/files/download/') WHERE `avatar` LIKE 'http://localhost:9091/files/download/%';
UPDATE `banner` SET `img` = REPLACE(`img`, 'http://localhost:9091/files/download/', 'http://localhost:22223/files/download/') WHERE `img` LIKE 'http://localhost:9091/files/download/%';
UPDATE `goods` SET `img` = REPLACE(`img`, 'http://localhost:9091/files/download/', 'http://localhost:22223/files/download/') WHERE `img` LIKE 'http://localhost:9091/files/download/%';
UPDATE `order_detail` SET `goods_img` = REPLACE(`goods_img`, 'http://localhost:9091/files/download/', 'http://localhost:22223/files/download/') WHERE `goods_img` LIKE 'http://localhost:9091/files/download/%';
UPDATE `user` SET `avatar` = REPLACE(`avatar`, 'http://localhost:9091/files/download/', 'http://localhost:22223/files/download/') WHERE `avatar` LIKE 'http://localhost:9091/files/download/%';
COMMIT;
