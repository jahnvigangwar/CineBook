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

-- Keep the original sample rows for booking history, while the active
-- catalogue below focuses on family and adventure films.
UPDATE movies SET is_active=FALSE
WHERE movie_id IN (1,2,3,4)
  AND title IN ('Interstellar','The Grand Budapest Hotel','Into the Wild','Midnight in Paris');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Percy Jackson & the Olympians: The Lightning Thief','FANTASY','1h 58m','PG',
       'A young demigod discovers his powers and sets out on an adventure to save Olympus.',
       'posters/percy-jackson.png',220,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Percy Jackson & the Olympians: The Lightning Thief');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Harry Potter and the Philosopher''s Stone','FANTASY','2h 32m','PG',
       'A young wizard begins his first year at a remarkable school of magic.',
       'posters/harry-potter.png',240,FALSE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Harry Potter and the Philosopher''s Stone');

-- Family favourites without supplied artwork use the app's title-card fallback.
INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Moana','ANIMATION','1h 47m','PG',
       'A determined island wayfinder sails across the ocean to help her people.',
       '',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Moana');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Frozen','ANIMATION','1h 42m','PG',
       'Two sisters set out to bring warmth back to their kingdom.',
       'posters/frozen.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Frozen');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Toy Story','ANIMATION','1h 21m','G',
       'A cowboy toy and his friends discover what it means to stick together.',
       '',200,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Toy Story');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Finding Nemo','ANIMATION','1h 40m','G',
       'A cautious clownfish crosses the ocean to find his missing son.',
       '',200,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Finding Nemo');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Aladdin','FANTASY','1h 30m','G',
       'A young street-smart dreamer discovers a magical lamp and a whole new world.',
       'posters/aladdin.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Aladdin');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Encanto','ANIMATION','1h 42m','PG',
       'A girl in a magical family discovers that she may be their greatest hope.',
       'posters/encanto.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Encanto');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Harry Potter and the Chamber of Secrets','FANTASY','2h 41m','PG',
       'Harry returns to Hogwarts as a hidden chamber puts the school in danger.',
       'posters/harry-potter-chamber.png',240,FALSE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Harry Potter and the Chamber of Secrets');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Percy Jackson: Sea of Monsters','FANTASY','1h 46m','PG',
       'Percy and his friends brave the Sea of Monsters to protect their camp.',
       'posters/percy-jackson-sea-of-monsters.png',220,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Percy Jackson: Sea of Monsters');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Winnie the Pooh','ANIMATION','1h 03m','G',
       'Pooh and his friends set off on a gentle adventure through the Hundred Acre Wood.',
       'posters/winnie-the-pooh.png',180,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Winnie the Pooh');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'The Hunger Games','ADVENTURE','2h 22m','UA',
       'Katniss volunteers for a televised contest where courage and cleverness are the keys to survival.',
       'posters/hunger-games.png',230,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='The Hunger Games');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Inside Out','ANIMATION','1h 35m','U',
       'Five emotions help a young girl navigate a big change in her life.',
       'posters/inside-out.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Inside Out');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Luca','ANIMATION','1h 35m','U',
       'Two young sea creatures discover friendship and adventure on the Italian Riviera.',
       'posters/luca.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Luca');

INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active)
SELECT 'Toy Story 2','ANIMATION','1h 32m','U',
       'Woody is swept into a new adventure, and his toy friends race to bring him home.',
       'posters/toy-story-2.png',210,TRUE
WHERE NOT EXISTS (SELECT 1 FROM movies WHERE title='Toy Story 2');

UPDATE movies SET is_active=TRUE
WHERE title IN ('Percy Jackson & the Olympians: The Lightning Thief',
                'Moana','Frozen','Toy Story','Finding Nemo','Aladdin','Encanto',
                'Percy Jackson: Sea of Monsters','Winnie the Pooh','The Hunger Games',
                'Inside Out','Luca','Toy Story 2');

-- Keep Harry Potter bookings and movie rows for history, but remove the titles
-- from the active movie catalogue and future schedule options.
UPDATE movies SET is_active=FALSE
WHERE title IN ('Harry Potter and the Philosopher''s Stone','Harry Potter and the Chamber of Secrets');

UPDATE movies SET poster='posters/percy-jackson.png'
WHERE title='Percy Jackson & the Olympians: The Lightning Thief';
UPDATE movies SET poster='posters/frozen.png' WHERE title='Frozen';
UPDATE movies SET poster='posters/toy-story-2.png' WHERE title='Toy Story 2';

INSERT INTO shows(movie_id,show_date,show_time,screen_name)
SELECT m.movie_id, CURDATE()+INTERVAL 1 DAY, t.show_time, t.screen_name
FROM movies m
JOIN (SELECT '11:00 AM' show_time,'Screen 1' screen_name
      UNION ALL SELECT '02:30 PM','Screen 2'
      UNION ALL SELECT '07:00 PM','Screen 1') t
WHERE m.is_active=TRUE AND NOT EXISTS (
  SELECT 1 FROM shows s WHERE s.movie_id=m.movie_id AND s.show_date=CURDATE()+INTERVAL 1 DAY
);

-- Schedule the family catalogue during the next week. NOT EXISTS keeps this
-- section safe to run again without creating duplicate show rows.
INSERT INTO shows(movie_id,show_date,show_time,screen_name)
SELECT m.movie_id,d.show_date,t.show_time,t.screen_name
FROM movies m
JOIN (
  SELECT CURDATE()+INTERVAL 1 DAY show_date UNION ALL
  SELECT CURDATE()+INTERVAL 2 DAY UNION ALL
  SELECT CURDATE()+INTERVAL 3 DAY UNION ALL
  SELECT CURDATE()+INTERVAL 4 DAY UNION ALL
  SELECT CURDATE()+INTERVAL 5 DAY UNION ALL
  SELECT CURDATE()+INTERVAL 6 DAY UNION ALL
  SELECT CURDATE()+INTERVAL 7 DAY
) d
JOIN (
  SELECT 'Percy Jackson & the Olympians: The Lightning Thief' title,'11:00 AM' show_time,'Screen 1' screen_name UNION ALL
  SELECT 'Moana','11:30 AM','Screen 2' UNION ALL
  SELECT 'Frozen','02:00 PM','Screen 2' UNION ALL
  SELECT 'Toy Story','04:30 PM','Screen 2' UNION ALL
  SELECT 'Finding Nemo','07:00 PM','Screen 2' UNION ALL
  SELECT 'Aladdin','10:00 AM','Screen 3' UNION ALL
  SELECT 'Encanto','01:00 PM','Screen 3' UNION ALL
  SELECT 'Percy Jackson: Sea of Monsters','06:00 PM','Screen 3' UNION ALL
  SELECT 'Winnie the Pooh','12:00 PM','Screen 4' UNION ALL
  SELECT 'The Hunger Games','09:30 PM','Screen 3' UNION ALL
  SELECT 'Inside Out','03:00 PM','Screen 4' UNION ALL
  SELECT 'Luca','05:30 PM','Screen 4' UNION ALL
  SELECT 'Toy Story 2','08:00 PM','Screen 4'
) t
WHERE m.title=t.title
  AND NOT EXISTS (
    SELECT 1 FROM shows s WHERE s.movie_id=m.movie_id AND s.show_date=d.show_date
      AND s.show_time=t.show_time AND s.screen_name=t.screen_name
  );
