
package cinebook;

import java.util.ArrayList;

public class MovieManager {

    private ArrayList<Movie> movies;

    public MovieManager() {
        movies = new ArrayList<>();

        movies.add(new Movie(1, "Interstellar",
                "Sci-Fi", 169, 200));

        movies.add(new Movie(2, "Inception",
                "Thriller", 148, 180));

        movies.add(new Movie(3, "The Dark Knight",
                "Action", 152, 200));
    }

    public ArrayList<Movie> getAllMovies() {
        return movies;
    }

    public Movie getMovieById(int movieId) {
        for (Movie movie : movies) {
            if (movie.movieId == movieId) {
                return movie;
            }
        }

        return null;
    }
}
