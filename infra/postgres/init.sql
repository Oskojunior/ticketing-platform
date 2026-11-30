-- Runs once, on the first start of an empty Postgres volume.
-- One database and one owner per service: a service can only touch its own data.
-- Local development passwords only.

CREATE USER user_service WITH PASSWORD 'user_service';
CREATE DATABASE user_service OWNER user_service;

CREATE USER event_service WITH PASSWORD 'event_service';
CREATE DATABASE event_service OWNER event_service;

CREATE USER order_service WITH PASSWORD 'order_service';
CREATE DATABASE order_service OWNER order_service;

CREATE USER notification_service WITH PASSWORD 'notification_service';
CREATE DATABASE notification_service OWNER notification_service;

-- By default every user may connect to every database; revoke that.
-- Owners keep CONNECT on their own database.
REVOKE CONNECT ON DATABASE user_service, event_service, order_service, notification_service FROM PUBLIC;
