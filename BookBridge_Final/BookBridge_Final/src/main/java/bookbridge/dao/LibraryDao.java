package bookbridge.dao;

import desktop.dao.JdbcStore;
import bookbridge.model.*;
import bookbridge.service.*;
import java.sql.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
public final class LibraryDao extends JdbcStore<LibraryService>{
    private final Clock clock;
    public LibraryDao(){super("bookbridge");clock=Clock.systemDefaultZone();}
    public LibraryDao(String url,Clock clock){super(url,true);this.clock=clock;}
    @Override protected LibraryService load(Connection c)throws SQLException{
        List<LibraryBook> books=new ArrayList<>();List<Member> members=new ArrayList<>();List<LoanRecord> loans=new ArrayList<>();List<Reservation> queue=new ArrayList<>();long next;
        try(PreparedStatement p=c.prepareStatement("SELECT * FROM books ORDER BY isbn");ResultSet r=p.executeQuery()){while(r.next())books.add(new LibraryBook(r.getString("isbn"),r.getString("title"),r.getString("author"),BookStatus.valueOf(r.getString("status"))));}
        try(PreparedStatement p=c.prepareStatement("SELECT * FROM members ORDER BY member_id");ResultSet r=p.executeQuery()){while(r.next())members.add(new Member(r.getString("member_id"),r.getString("full_name"),MembershipType.valueOf(r.getString("membership_type"))));}
        try(PreparedStatement p=c.prepareStatement("SELECT * FROM loans ORDER BY arrival_order");ResultSet r=p.executeQuery()){while(r.next())loans.add(new LoanRecord(r.getString("loan_id"),r.getString("isbn"),r.getString("member_id"),r.getObject("issued_on",LocalDate.class),r.getObject("due_on",LocalDate.class),r.getObject("returned_on",LocalDate.class),r.getBigDecimal("daily_fine")));}
        try(PreparedStatement p=c.prepareStatement("SELECT * FROM reservations ORDER BY arrival_order");ResultSet r=p.executeQuery()){while(r.next())queue.add(new Reservation(r.getString("reservation_id"),r.getString("isbn"),r.getString("member_id"),r.getObject("requested_on",LocalDate.class),r.getInt("requested_days")));}
        try(PreparedStatement p=c.prepareStatement("SELECT next_reservation FROM app_state WHERE id=1");ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Metadata missing.");next=r.getLong(1);}
        return LibraryService.restore(clock,CirculationPolicy.coursework(),books,members,loans,queue,next);
    }
    @Override protected void save(Connection c,LibraryService s)throws SQLException{
        s.assertConsistent();clear(c,"DELETE FROM reservations");clear(c,"DELETE FROM loans");clear(c,"DELETE FROM books");clear(c,"DELETE FROM members");
        try(PreparedStatement p=c.prepareStatement("INSERT INTO books VALUES(?,?,?,?)")){for(var b:s.listBooks()){p.setString(1,b.isbn());p.setString(2,b.title());p.setString(3,b.author());p.setString(4,b.status().name());one(p);}}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO members VALUES(?,?,?)")){for(var m:s.listMembers()){p.setString(1,m.memberId());p.setString(2,m.fullName());p.setString(3,m.type().name());one(p);}}
        int index=0;
        try(PreparedStatement p=c.prepareStatement("INSERT INTO loans VALUES(?,?,?,?,?,?,?,?)")){for(var l:s.loanHistory()){p.setString(1,l.loanId());p.setInt(2,++index);p.setString(3,l.isbn());p.setString(4,l.memberId());p.setObject(5,l.issuedOn());p.setObject(6,l.dueOn());p.setObject(7,l.returnedOn());p.setBigDecimal(8,l.dailyFineRate());one(p);}}
        index=0;
        try(PreparedStatement p=c.prepareStatement("INSERT INTO reservations VALUES(?,?,?,?,?,?)")){for(var r:s.pendingReservations()){p.setString(1,r.reservationId());p.setInt(2,++index);p.setString(3,r.isbn());p.setString(4,r.memberId());p.setObject(5,r.requestedOn());p.setInt(6,r.requestedDays());one(p);}}
        try(PreparedStatement p=c.prepareStatement("UPDATE app_state SET next_reservation=? WHERE id=1")){p.setLong(1,s.snapshot().nextReservationNumber());one(p);}
    }
}
