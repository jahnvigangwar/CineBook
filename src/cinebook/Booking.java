package cinebook;

public class Booking {
    public int id, userId, showId, seats;
    public String bookingCode, customerName, movieTitle, showDate, showTime, seatLabels, status;
    public double total;

    public Booking(int id, int userId, int showId, String bookingCode, String customerName,
                   String movieTitle, String showDate, String showTime, String seatLabels,
                   int seats, double total, String status) {
        this.id=id; this.userId=userId; this.showId=showId; this.bookingCode=bookingCode;
        this.customerName=customerName; this.movieTitle=movieTitle; this.showDate=showDate;
        this.showTime=showTime; this.seatLabels=seatLabels; this.seats=seats;
        this.total=total; this.status=status;
    }
}
