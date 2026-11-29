# CineBook

[![Ant build](https://github.com/jahnvigangwar/CineBook/actions/workflows/ant-build.yml/badge.svg?branch=feature%2Fcinebook-ui-polish)](https://github.com/jahnvigangwar/CineBook/actions/workflows/ant-build.yml)
![Java Swing](https://img.shields.io/badge/Java-Swing-orange)
![Database](https://img.shields.io/badge/Database-MySQL-blue)

A polished academic desktop movie-booking prototype built with **Java Swing**, **JDBC**, and **MySQL**.

## Included

- Pastel, professional desktop interface with sidebar navigation.
- Cross-platform Swing theme with visible, colored actions, a branded header/footer, and an active navigation state.
- Home screen with a poster carousel, book actions, and a family movie catalogue including both Percy Jackson films, Aladdin, Encanto, Frozen, Toy Story, Toy Story 2, Inside Out, Luca, The Hunger Games, Finding Nemo, Moana, and Winnie the Pooh.
- My Bookings ticket wallet with upcoming counts, spend summary, show details, seats, booking code, and status.
- Supplied movie photos are center-cropped to portrait poster dimensions. Movies without supplied artwork use a matching pastel title card.
- Movie → show → seat selection → booking confirmation flow.
- Seven-day show-date picker and theatre-style seat selection with an aisle and booked-seat status.
- Customer booking history shown as movie tickets instead of a raw data table. Harry Potter titles are inactive in the catalogue; existing bookings stay preserved in the database.
- Admin workspace with movie catalogue management, future show scheduling, and booking cancellation.
- JDBC repository and MySQL schema/setup script.
- MySQL connection errors are shown in the UI. Movies, shows, seats, and bookings are read from the configured database.
- Runtime diagnostics are appended to `logs/cinebook.log`; the log records selection and booking steps without database passwords.

## Requirements

- JDK 21 or newer (NetBeans 32 supports JDK 21, 25, or 27).
- Apache NetBeans.
- MySQL Server and MySQL Workbench.
- MySQL Connector/J JAR.

## Open in NetBeans

1. Extract `CineBook.zip` to a folder such as `~/NetBeansProjects/CineBook`.
2. In NetBeans choose **File → Open Project**.
3. Select the extracted `CineBook` folder (the one containing `build.xml` and `nbproject`).
4. If prompted, set the project JDK to JDK 21 or newer.
5. Add MySQL Connector/J to the project's `lib` folder (instructions below).
6. Right-click the project and choose **Clean and Build**, then **Run**.

## Add MySQL Connector/J

Download the current **MySQL Connector/J** platform-independent ZIP from the official MySQL downloads page:
https://dev.mysql.com/downloads/connector/j/

Extract it and copy the `.jar` file (named similar to `mysql-connector-j-9.x.x.jar`) into this project's `lib/` folder. The Ant build automatically includes JARs in `lib`.

## Set up MySQL

The setup script creates the database, tables, sample movies, shows, and demo accounts.

```bash
cd ~/NetBeansProjects/CineBook
chmod +x scripts/setup-mysql.sh
./scripts/setup-mysql.sh
```

The script asks for the local MySQL root username and password. If your local root account has no password, the `-p` prompt can be left blank by pressing Enter only if your MySQL client accepts that; otherwise run the SQL manually in Workbench using `sql/schema.sql`.

### Create/verify the application account

Run in MySQL Workbench (choose a private password and use it consistently):

```sql
CREATE USER IF NOT EXISTS 'cinebook_user'@'localhost'
IDENTIFIED BY 'choose-a-private-password';

GRANT ALL PRIVILEGES ON cinebook.*
TO 'cinebook_user'@'localhost';

FLUSH PRIVILEGES;
```

### Configure the Java application

Copy `db.properties.example` to `db.properties`, then set your local password:

```bash
cp db.properties.example db.properties
```

Edit `db.properties` and replace `CHANGE_ME`. Do not commit or share this file.

## Local admin settings

The admin gate reads credentials from `admin.properties`, which is excluded from Git. Copy `admin.properties.example` to `admin.properties` and set a private local email and password before opening the Admin workspace. The sample SQL admin row is seed data only and is not used to sign in. Before real use, replace the local gate with database-backed authentication and password hashing.

## Important current limitations / next development tasks

1. Add proper customer registration, login, logout, and database-backed session identity. The current UI uses the seeded demo customer account.
2. Implement database-backed admin authentication and secure password hashing (BCrypt/Argon2).
3. Add a dedicated seat inventory table with a unique `(show_id, seat_label)` constraint. The current app serializes booking attempts by locking the selected show row and checks confirmed bookings inside the same transaction.
5. Add booking cancellation rules and prevent cancellation of already-cancelled bookings.
6. Add movie deactivation/deletion and showtime editing/deletion.
7. Improve admin booking table with filters/search and status display.
8. Add input validation, exception logging, and automated tests.
9. Move database credentials out of local properties for any real deployment.
10. Add report/receipt printing and project documentation.

## Project layout

```text
CineBook/
├── src/cinebook/       Java source
├── static/posters/     Local poster artwork (SVG sources and cropped PNG display images)
├── sql/schema.sql      Database and sample data
├── scripts/            MySQL setup helper
├── lib/                Put MySQL Connector/J here
├── nbproject/          NetBeans project metadata
├── build.xml           Ant build
└── db.properties.example
```

This is a learning/demo project, not production ticketing software.
