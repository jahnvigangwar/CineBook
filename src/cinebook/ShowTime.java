package cinebook;

public class ShowTime {
    public int id, movieId;
    public String showDate, showTime, screenName;

    public ShowTime(int id, int movieId, String showDate, String showTime, String screenName) {
        this.id = id; this.movieId = movieId; this.showDate = showDate;
        this.showTime = showTime; this.screenName = screenName;
    }

    @Override public String toString() {
        return showDate + "  •  " + showTime + "  •  " + screenName;
    }
}
