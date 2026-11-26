package bookbridge.test;
import bookbridge.model.*;
import bookbridge.service.*;
import bookbridge.exception.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

public final class ServiceTest {
    private static int passed;
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-11-26T04:00:00Z"),ZoneId.of("Asia/Manila"));
    @FunctionalInterface interface Test{void run()throws Exception;}
    static void test(String label,Test t)throws Exception{t.run();passed++;System.out.println("PASS | "+label);}
    static void check(boolean value){if(!value)throw new AssertionError();}
    static void reject(Test t,Class<? extends Throwable> type)throws Exception{try{t.run();throw new AssertionError("Expected "+type.getSimpleName());}catch(Exception e){if(!type.isInstance(e))throw e;System.out.println("  recovered: "+e.getMessage());}}
    static LibraryService fixture()throws Exception{
        var s=new LibraryService(CLOCK,CirculationPolicy.coursework());
        s.registerMember(new Member("S1","Earl Christian Velasquez",MembershipType.STUDENT));
        s.registerMember(new Member("S2","John Joseph Cuaresma",MembershipType.STUDENT));
        s.registerMember(new Member("F1","Patrick Andrei Agosto",MembershipType.FACULTY));
        s.registerMember(new Member("G1","Guest example",MembershipType.GUEST));
        for(int i=1;i<=6;i++)s.addBook(new LibraryBook("B"+i,"Book "+i,"Author "+i));return s;
    }
    public static void main(String[] args)throws Exception{
        test("B01 actual TSA2 duration and fee policies",()->{var p=CirculationPolicy.coursework();check(p.forType(MembershipType.STUDENT).maxLoanDays()==14&&p.forType(MembershipType.FACULTY).maxLoanDays()==30&&p.forType(MembershipType.GUEST).maxLoanDays()==7);var s=fixture();check(s.estimateLateFee("S1",2).equals(new BigDecimal("10.00"))&&s.estimateLateFee("F1",2).equals(new BigDecimal("4.00"))&&s.estimateLateFee("G1",2).equals(new BigDecimal("20.00")));});
        test("B02 duplicate book and member unchanged",()->{var s=fixture();var before=s.snapshot();reject(()->s.addBook(new LibraryBook("B1","Other","Other")),DuplicateEntityException.class);reject(()->s.registerMember(new Member("S1","Other",MembershipType.GUEST)),DuplicateEntityException.class);check(before.equals(s.snapshot()));s.assertConsistent();});
        test("B03 issue and unavailable rejection",()->{var s=fixture();s.issueLoan("L1","B1","S1",14);var before=s.snapshot();reject(()->s.issueLoan("L2","B1","S2",7),ItemUnavailableException.class);check(before.equals(s.snapshot()));s.assertConsistent();});
        test("B04 loan-day boundary rejection",()->{var s=fixture();reject(()->s.issueLoan("L1","B1","G1",8),LoanLimitExceededException.class);check(s.summary(s.today()).activeLoans()==0);s.issueLoan("L2","B1","G1",7);});
        test("B05 active loan limit",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.issueLoan("L2","B2","S1",7);reject(()->s.issueLoan("L3","B3","S1",7),LoanLimitExceededException.class);check(s.findBook("B3").orElseThrow().status()==BookStatus.AVAILABLE);s.assertConsistent();});
        test("B06 repeated return rejected with history preserved",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.returnBook("L1");var before=s.snapshot();reject(()->s.returnBook("L1"),EntityNotFoundException.class);check(before.equals(s.snapshot()));});
        test("B07 reservation FIFO after return",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",7);s.reserveBook("B1","F1",14);s.returnBook("L1");check(s.findBook("B1").orElseThrow().status()==BookStatus.RESERVED);check(s.processNextReservation("B1","L2",7).orElseThrow().memberId().equals("S2"));check(s.pendingReservations().get(0).memberId().equals("F1"));s.assertConsistent();});
        test("B08 failed queue handoff preserves head",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","G1",30);s.returnBook("L1");var before=s.snapshot();reject(()->s.processNextReservation("B1","L2",30),LoanLimitExceededException.class);check(before.equals(s.snapshot()));});
        test("B09 cancel last reservation releases reserved book",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);var r=s.reserveBook("B1","S2",7);s.returnBook("L1");s.cancelReservation(r.reservationId());check(s.findBook("B1").orElseThrow().status()==BookStatus.AVAILABLE);s.assertConsistent();});
        test("B10 cancel while checked out preserves loan",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);var r=s.reserveBook("B1","S2",7);s.cancelReservation(r.reservationId());check(s.findBook("B1").orElseThrow().status()==BookStatus.CHECKED_OUT);s.assertConsistent();});
        test("B11 empty queue and missing entities",()->{var s=fixture();check(s.processNextReservation("B1","L1",7).isEmpty()&&s.findBook("missing").isEmpty());reject(()->s.cancelReservation("missing"),EntityNotFoundException.class);});
        test("B12 duplicate reservation and self-reservation",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",7);reject(()->s.reserveBook("B1","S2",7),DuplicateEntityException.class);reject(()->s.reserveBook("B1","S1",7),ItemUnavailableException.class);s.assertConsistent();});
        test("B13 overdue fine freezes on return",()->{var s=fixture();s.issueLoan("L1","B1","S1",s.today().minusDays(10),7);check(s.summary(s.today()).totalEstimatedFines().equals(new BigDecimal("15.00")));s.returnBook("L1");check(s.summary(s.today().plusDays(100)).totalEstimatedFines().equals(new BigDecimal("15.00")));});
        test("B14 catalog member update and protected deletion",()->{var s=fixture();s.updateBook("B1","New title","New author");s.updateMember("S1","New name",MembershipType.FACULTY);s.issueLoan("L1","B1","S1",30);reject(()->s.removeBook("B1"),ItemUnavailableException.class);reject(()->s.removeMember("S1"),ItemUnavailableException.class);reject(()->s.updateMember("S1","New name",MembershipType.GUEST),InvalidLoanRequestException.class);check(s.findBook("B1").orElseThrow().title().equals("New title"));});
        test("B15 delete unused records",()->{var s=fixture();s.removeBook("B6");s.removeMember("G1");check(s.findBook("B6").isEmpty()&&s.findMember("G1").isEmpty());s.assertConsistent();});
        test("B16 search filters and stable loan sort",()->{var s=fixture();s.issueLoan("Z","B1","S1",7);s.issueLoan("A","B2","S2",7);check(s.searchTitles("BOOK").size()==6&&s.booksByStatus(BookStatus.AVAILABLE).size()==4&&s.membersByType(MembershipType.STUDENT).size()==2&&s.sortedActiveLoans(s.today()).get(0).loanId().equals("A"));});
        test("B17 aggregate totals",()->{var s=fixture();s.issueLoan("L1","B1","F1",14);s.reserveBook("B1","S1",7);var summary=s.summary(s.today());check(summary.availableBooks()==5&&summary.checkedOutBooks()==1&&summary.activeLoans()==1&&summary.pendingReservations()==1&&summary.activeLoansByType().get(MembershipType.FACULTY)==1);System.out.println("  "+summary);});
        test("B18 defensive immutable snapshot",()->{var s=fixture();reject(()->s.listBooks().clear(),UnsupportedOperationException.class);reject(()->s.snapshot().books().clear(),UnsupportedOperationException.class);check(s.listBooks().size()==6);});
        test("B19 restore preserves state and sequence",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.reserveBook("B1","S2",7);var b=s.snapshot();var restored=LibraryService.restore(CLOCK,CirculationPolicy.coursework(),new ArrayList<>(b.books().values()),new ArrayList<>(b.members().values()),b.history(),b.reservations(),b.nextReservationNumber());check(b.equals(restored.snapshot()));restored.assertConsistent();});
        test("B20 quote-like text stored as literal domain data",()->{var s=fixture();s.addBook(new LibraryBook("Q","O'Reilly'); DROP TABLE books;--","Author"));check(s.searchTitles("DROP TABLE").size()==1&&s.listBooks().size()==7);});
        test("B21 invalid dates and blank input recover",()->{var s=fixture();reject(()->new LibraryBook(" ","Title","Author"),IllegalArgumentException.class);s.issueLoan("L1","B1","S1",7);var before=s.snapshot();reject(()->s.returnBook("L1",s.today().minusDays(1)),IllegalArgumentException.class);check(before.equals(s.snapshot()));});
        test("B22 loan IDs cannot be reused after return",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);s.returnBook("L1");reject(()->s.issueLoan("L1","B2","S1",7),DuplicateEntityException.class);s.assertConsistent();});
        test("B23 TSA2 unavailable-before-duration assessment and all-outcome quote",()->{var s=fixture();s.issueLoan("L1","B1","S1",7);var gateway=new BorrowRequestGateway(s);var reserved=gateway.request("L2","B1","G1",30,2);check(reserved.outcome()==RequestOutcome.RESERVED&&reserved.estimatedFine().equals(new BigDecimal("20.00")));var rejected=gateway.request("L3","B2","G1",30,2);check(rejected.outcome()==RequestOutcome.REJECTED&&rejected.estimatedFine().equals(new BigDecimal("20.00")));s.assertConsistent();});
        test("B24 normalized blank keys and global day range rejected",()->{reject(()->new LibraryBook("---","Title","Author"),IllegalArgumentException.class);var s=fixture();s.issueLoan("L1","B1","S1",7);reject(()->s.reserveBook("B1","S2",31),IllegalArgumentException.class);check(s.pendingReservations().isEmpty());});
        System.out.println("TOTAL: "+passed+" passed, 0 failed");
    }
}
