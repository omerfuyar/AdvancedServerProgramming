# ASP Final Project Plugin Catalog

This project is a plugin catalog server that serves plugins with reviews to people.
Anyone can access any plugin and its reviews.
Logged in users can review any other plugin in the platform.
Only an admin can create, edit or delete plugins.

## Running

- Run `setup.sql` as administrator to setup the database.
- Run `reset.sql` to configure the database.
- Run `./gradlew bootRun` (or `.\gradlew.bat bootRun` for windows) to start the app.
- Then you can run `api.http` and tests to test the app.
