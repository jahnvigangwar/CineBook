CREATE DATABASE IF NOT EXISTS cinebook
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cinebook;

CREATE TABLE IF NOT EXISTS users (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(160) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('CUSTOMER','ADMIN') NOT NULL DEFAULT 'CUSTOMER',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS movies (
  movie_id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(180) NOT NULL,
  genre VARCHAR(80) NOT NULL,
  duration VARCHAR(30) NOT NULL,
  rating VARCHAR(12) NOT NULL DEFAULT 'UA',
  description TEXT,
  poster VARCHAR(255) DEFAULT '',
  price DECIMAL(10,2) NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shows (
  show_id INT AUTO_INCREMENT PRIMARY KEY,
  movie_id INT NOT NULL,
  show_date DATE NOT NULL,
  show_time VARCHAR(30) NOT NULL,
  screen_name VARCHAR(60) NOT NULL DEFAULT 'Screen 1',
  FOREIGN KEY (movie_id) REFERENCES movies(movie_id)
);

CREATE TABLE IF NOT EXISTS bookings (
  booking_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  show_id INT NOT NULL,
  booking_code VARCHAR(40) NOT NULL UNIQUE,
  total_amount DECIMAL(10,2) NOT NULL,
  status ENUM('CONFIRMED','CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(user_id),
  FOREIGN KEY (show_id) REFERENCES shows(show_id)
);

CREATE TABLE IF NOT EXISTS booking_details (
  detail_id INT AUTO_INCREMENT PRIMARY KEY,
  booking_id INT NOT NULL,
  seat_label VARCHAR(8) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  UNIQUE KEY uq_show_seat_booking (booking_id, seat_label),
  FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE
);

-- Demo customer and admin accounts for this academic prototype.
-- Replace the demo credentials and implement password hashing before real use.
INSERT IGNORE INTO users(full_name,email,password_hash,role) VALUES
('Demo Customer','customer@cinebook.local','demo-customer','CUSTOMER'),
('CineBook Admin','admin@cinebook.local','not-configured','ADMIN');

INSERT IGNORE INTO movies(movie_id,title,genre,duration,rating,description,poster,price,is_active) VALUES
(1,'Interstellar','SCI-FI','2h 49m','UA','A journey beyond the stars.','posters/interstellar.svg',220,TRUE),
(2,'The Grand Budapest Hotel','COMEDY','1h 39m','A','A charming concierge and his protégé embark on an adventure.','posters/grand-budapest.svg',190,TRUE),
(3,'Into the Wild','DRAMA','2h 28m','UA','A young traveller searches for a life less ordinary.','posters/into-wild.svg',180,TRUE),
(4,'Midnight in Paris','ROMANCE','1h 34m','UA','A nostalgic writer discovers a world of midnight possibilities.','posters/midnight-paris.svg',200,TRUE);

INSERT INTO shows(movie_id,show_date,show_time,screen_name)
SELECT m.movie_id, CURDATE()+INTERVAL 1 DAY, t.show_time, t.screen_name
FROM movies m
JOIN (SELECT '11:00 AM' show_time,'Screen 1' screen_name
      UNION ALL SELECT '02:30 PM','Screen 2'
      UNION ALL SELECT '07:00 PM','Screen 1') t
WHERE NOT EXISTS (
  SELECT 1 FROM shows s WHERE s.movie_id=m.movie_id AND s.show_date=CURDATE()+INTERVAL 1 DAY
);
