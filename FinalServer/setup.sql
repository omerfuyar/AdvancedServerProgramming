CREATE DATABASE plugindb;

CREATE USER 'pluginapp'@'localhost' IDENTIFIED BY 'pluginapp1234';

GRANT ALL PRIVILEGES ON plugindb.* TO 'pluginapp'@'localhost';
