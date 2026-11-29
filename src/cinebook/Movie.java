package cinebook;

public class Movie {
    public int id;
    public String title, genre, duration, rating, description, poster;
    public double price;
    public boolean active;

    public Movie(int id, String title, String genre, String duration,
                 String rating, String description, String poster,
                 double price, boolean active) {
        this.id = id; this.title = title; this.genre = genre;
        this.duration = duration; this.rating = rating;
        this.description = description; this.poster = poster;
        this.price = price; this.active = active;
    }
}
