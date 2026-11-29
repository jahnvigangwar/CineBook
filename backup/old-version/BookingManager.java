
package cinebook;

import java.util.ArrayList;

public class BookingManager {

    private ArrayList<Booking> bookings = new ArrayList<>();

    public void addBooking(Booking booking) {
        bookings.add(booking);
    }

    public ArrayList<Booking> getAllBookings() {
        return bookings;
    }

    public ArrayList<Booking> getBookingsByUser(int userId) {
        ArrayList<Booking> result = new ArrayList<>();

        for (Booking booking : bookings) {
            if (booking.user.userId == userId) {
                result.add(booking);
            }
        }

        return result;
    }
}
