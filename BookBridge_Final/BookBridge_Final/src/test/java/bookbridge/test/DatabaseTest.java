package bookbridge.test;
import bookbridge.dao.LibraryDao;
import bookbridge.model.*;
import bookbridge.exception.*;
import desktop.dao.PersistenceException;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Real JDBC acceptance suite: exits unsuccessfully when driver/setup is unavailable. */
public final class DatabaseTest {
    private static int passed;
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-11-26T04:00:00Z"),ZoneId.of("Asia/Manila"));
    @FunctionalInterface interface Test{void run()throws Exception;}
    static void test(String label,Test t)throws Exception{t.run();passed++;System.out.println("PASS | "+label);}
    static void check(boolean v){if(!v)throw new AssertionError();}
    static LibraryDao db()throws Exception{var d=new LibraryDao("jdbc:h2:mem:book"+System.nanoTime()+";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000",CLOCK);d.initialize();d.change(s->{s.addBook(new LibraryBook("B1","First","Author"));s.addBook(new LibraryBook("B2","Second","Author"));s.registerMember(new Member("S1","First member",MembershipType.STUDENT));s.registerMember(new Member("S2","Second member",MembershipType.GUEST));});return d;}
    public static void main(String[]args)throws Exception{
        Class.forName("org.h2.Driver");
        if(args.length==2){var d=new LibraryDao(args[1],CLOCK);d.initialize();if(args[0].equals("--write"))d.change(s->{s.addBook(new LibraryBook("B1","Persistent","Author"));s.registerMember(new Member("S1","Member",MembershipType.STUDENT));s.issueLoan("L1","B1","S1",7);});else{check(d.read().findActiveLoan("L1").isPresent());d.read().assertConsistent();}return;}
        test("D01 schema and catalog member reload",()->{var d=db();d.initialize();check(d.read().listBooks().size()==2&&d.read().listMembers().size()==2);});
        test("D02 prepared SQL literal quotes",()->{var d=db();String text="O'Reilly'); DROP TABLE books;--";d.change(s->s.updateBook("B1",text,"Author"));check(d.read().findBook("B1").orElseThrow().title().equals(text)&&d.read().listBooks().size()==2);});
        test("D03 duplicate transaction rollback",()->{var d=db();try{d.change(s->s.addBook(new LibraryBook("B1","Other","Other")));throw new AssertionError();}catch(DuplicateEntityException expected){check(d.read().findBook("B1").orElseThrow().title().equals("First"));}});
        test("D04 issue saves loan book status and indexes",()->{var d=db();d.change(s->s.issueLoan("L1","B1","S1",7));check(d.read().findBook("B1").orElseThrow().status()==BookStatus.CHECKED_OUT);d.read().assertConsistent();});
        test("D05 unavailable and guest limit unchanged",()->{var d=db();d.change(s->s.issueLoan("L1","B1","S2",7));try{d.change(s->s.issueLoan("L2","B2","S2",7));throw new AssertionError();}catch(LoanLimitExceededException expected){check(d.read().findBook("B2").orElseThrow().status()==BookStatus.AVAILABLE);}try{d.change(s->s.issueLoan("L3","B1","S1",7));throw new AssertionError();}catch(ItemUnavailableException expected){check(d.read().loanHistory().size()==1);}});
        test("D06 return and repeat recovery",()->{var d=db();d.change(s->s.issueLoan("L1","B1","S1",7));d.change(s->s.returnBook("L1"));try{d.change(s->s.returnBook("L1"));throw new AssertionError();}catch(EntityNotFoundException expected){check(d.read().findBook("B1").orElseThrow().status()==BookStatus.AVAILABLE);}});
        test("D07 reserve return process persists FIFO",()->{var d=db();d.change(s->{s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",7);s.returnBook("L1");});d.change(s->s.processNextReservation("B1","L2",7));check(d.read().findActiveLoan("L2").orElseThrow().memberId().equals("S2")&&d.read().pendingReservations().isEmpty());});
        test("D08 failed queue handoff preserves reservation",()->{var d=db();d.change(s->{s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",30);s.returnBook("L1");});try{d.change(s->s.processNextReservation("B1","L2",30));throw new AssertionError();}catch(LoanLimitExceededException expected){check(d.read().pendingReservations().size()==1&&d.read().findBook("B1").orElseThrow().status()==BookStatus.RESERVED);}});
        test("D09 cancellation and counter survive reload",()->{var d=db();d.change(s->{s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",7);});d.change(s->s.cancelReservation("R1"));d.change(s->s.reserveBook("B1","S2",7));check(d.read().pendingReservations().get(0).reservationId().equals("R2"));});
        test("D10 catalog member edits and deletes",()->{var d=db();d.change(s->{s.updateBook("B1","Renamed","Writer");s.updateMember("S1","Renamed member",MembershipType.FACULTY);s.removeBook("B2");s.removeMember("S2");});check(d.read().listBooks().size()==1&&d.read().findMember("S1").orElseThrow().type()==MembershipType.FACULTY);});
        test("D11 protected history deletion rollback",()->{var d=db();d.change(s->{s.issueLoan("L1","B1","S1",7);s.returnBook("L1");});try{d.change(s->s.removeBook("B1"));throw new AssertionError();}catch(ItemUnavailableException expected){check(d.read().loanHistory().size()==1);}});
        test("D12 SQL constraint failure restores entire snapshot",()->{var d=db();try{d.change(s->s.updateBook("B1","x".repeat(501),"Writer"));throw new AssertionError();}catch(PersistenceException expected){check(d.read().findBook("B1").orElseThrow().title().equals("First")&&expected.getCause()!=null);}});
        test("D13 callback and interruption rollback",()->{var d=db();try{d.change(s->{s.removeBook("B2");throw new InvalidLoanRequestException("Forced rejection");});throw new AssertionError();}catch(InvalidLoanRequestException expected){check(d.read().listBooks().size()==2);}try{d.change(s->{s.removeBook("B2");Thread.currentThread().interrupt();});throw new AssertionError();}catch(InterruptedException expected){Thread.interrupted();check(d.read().listBooks().size()==2);}finally{Thread.interrupted();}});
        test("D14 outage has actionable error and cause",()->{var d=db();try{new LibraryDao("jdbc:h2:tcp://127.0.0.1:1/missing",CLOCK).read();throw new AssertionError();}catch(PersistenceException expected){check(expected.getCause()!=null&&d.read().listBooks().size()==2);}});
        test("D15 separate JVM restart persistence",()->{Path dir=Files.createTempDirectory("book-restart-");String url="jdbc:h2:"+dir.resolve("db").toAbsolutePath();for(String mode:new String[]{"--write","--read"}){Process p=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-cp",System.getProperty("java.class.path"),DatabaseTest.class.getName(),mode,url).inheritIO().start();check(p.waitFor()==0);}});
        System.out.println("TOTAL: "+passed+" passed, 0 failed");
    }
}
