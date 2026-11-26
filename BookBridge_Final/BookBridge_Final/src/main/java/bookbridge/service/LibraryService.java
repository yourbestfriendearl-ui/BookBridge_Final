package bookbridge.service;

import bookbridge.exception.*;
import bookbridge.model.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.*;

/** Single owner of mutable business state. Validate first, then commit under one lock. */
public final class LibraryService {
    private final Map<String, LibraryBook> books = new LinkedHashMap<>();
    private final Map<String, Member> members = new LinkedHashMap<>();
    private final Map<String, LoanRecord> activeLoans = new LinkedHashMap<>();
    private final Queue<Reservation> reservations = new ArrayDeque<>();
    private final Set<String> checkedOutIsbns = new LinkedHashSet<>();
    private final List<LoanRecord> history = new ArrayList<>();
    private final Clock clock;
    private final CirculationPolicy policy;
    private long nextReservationNumber = 1;

    public LibraryService(Clock clock, CirculationPolicy policy) {
        this.clock = Objects.requireNonNull(clock); this.policy = Objects.requireNonNull(policy);
    }
    public LocalDate today() { return LocalDate.now(clock); }

    public synchronized void registerMember(Member member) throws DuplicateEntityException {
        Objects.requireNonNull(member);
        if (members.containsKey(member.memberId())) throw new DuplicateEntityException("Member " + member.memberId() + " already exists. Use another ID.");
        members.put(member.memberId(), member);
    }
    public synchronized void addBook(LibraryBook book) throws DuplicateEntityException {
        Objects.requireNonNull(book);
        if (books.containsKey(book.isbn())) throw new DuplicateEntityException("ISBN " + book.isbn() + " already exists. Keep one catalog copy per ISBN.");
        if (book.status() != BookStatus.AVAILABLE) throw new IllegalArgumentException("New books must start AVAILABLE.");
        books.put(book.isbn(), book);
    }
    public synchronized Optional<LibraryBook> findBook(String isbn) { return Optional.ofNullable(books.get(LibraryBook.key(isbn))); }
    public synchronized Optional<Member> findMember(String id) { return Optional.ofNullable(members.get(LibraryBook.key(id))); }
    public synchronized Optional<LoanRecord> findActiveLoan(String id) { return Optional.ofNullable(activeLoans.get(LibraryBook.key(id))); }
    public synchronized List<LibraryBook> listBooks() { return List.copyOf(books.values()); }
    public synchronized List<Member> listMembers() { return List.copyOf(members.values()); }
    public synchronized List<LoanRecord> loanHistory() { return List.copyOf(history); }
    public synchronized List<Reservation> pendingReservations() { return List.copyOf(reservations); }
    public synchronized Set<String> checkedOutIsbns() { return Set.copyOf(checkedOutIsbns); }
    public synchronized List<LibraryBook> searchTitles(String keyword) {
        String needle = Objects.requireNonNull(keyword).strip().toLowerCase(Locale.ROOT);
        return books.values().stream().filter(b -> b.title().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }
    public synchronized List<LibraryBook> booksByStatus(BookStatus status) {
        Objects.requireNonNull(status); return books.values().stream().filter(b -> b.status() == status).toList();
    }
    public synchronized List<Member> membersByType(MembershipType type) {
        Objects.requireNonNull(type); return members.values().stream().filter(m -> m.type() == type).toList();
    }
    public synchronized List<LoanRecord> loansByStatus(LoanStatus status, LocalDate asOf) {
        Objects.requireNonNull(status); Objects.requireNonNull(asOf);
        return history.stream().filter(l -> l.status(asOf) == status).toList();
    }
    public synchronized List<LoanRecord> sortedActiveLoans(LocalDate asOf) {
        Objects.requireNonNull(asOf);
        Comparator<LoanRecord> order = Comparator.comparing((LoanRecord l) -> !l.isOverdue(asOf))
            .thenComparing(LoanRecord::dueOn).thenComparing(LoanRecord::loanId);
        return activeLoans.values().stream().sorted(order).toList();
    }
    public synchronized LoanRecord issueLoan(String loanId, String isbn, String memberId, int days) throws LibraryException {
        return issueLoan(loanId, isbn, memberId, today(), days);
    }
    public synchronized LoanRecord issueLoan(String loanId, String isbn, String memberId, LocalDate issuedOn, int days) throws LibraryException {
        LibraryBook book = requireBook(isbn); Member member = requireMember(memberId);
        if (book.status() != BookStatus.AVAILABLE || firstReservation(book.isbn()).isPresent())
            throw new ItemUnavailableException("ISBN " + book.isbn() + " is " + book.status() + ". Reserve it, or process its waiting reservation.");
        LoanRecord next = prepareLoan(loanId, book, member, issuedOn, days);
        commitLoan(next);
        return next;
    }
    public synchronized LoanRecord returnBook(String loanId, LocalDate returnedOn) throws LibraryException {
        String id = LibraryBook.key(loanId);
        LoanRecord old = activeLoans.get(id);
        if (old == null) throw new EntityNotFoundException("No active loan " + id + ". Check the ID or loan history.");
        Objects.requireNonNull(returnedOn, "returnedOn");
        if (returnedOn.isBefore(old.issuedOn())) throw new IllegalArgumentException("A return cannot precede its issue date.");
        LoanRecord closed = old.returned(returnedOn);
        int historyIndex = history.indexOf(old);
        if (historyIndex < 0) throw new IllegalStateException("Active loan is missing from history.");
        LibraryBook nextBook = books.get(old.isbn()).withStatus(firstReservation(old.isbn()).isPresent() ? BookStatus.RESERVED : BookStatus.AVAILABLE);
        // Every fallible business check above happens before any collection changes.
        history.set(historyIndex, closed); activeLoans.remove(id); checkedOutIsbns.remove(old.isbn()); books.put(old.isbn(), nextBook);
        return closed;
    }
    public synchronized LoanRecord returnBook(String loanId) throws LibraryException { return returnBook(loanId, today()); }
    public synchronized Reservation reserveBook(String isbn, String memberId, int requestedDays) throws LibraryException {
        LibraryBook book = requireBook(isbn); Member member = requireMember(memberId);
        if (requestedDays < 1 || requestedDays > 30) throw new IllegalArgumentException("Requested days must be 1-30.");
        if (book.status() == BookStatus.AVAILABLE) throw new ItemUnavailableException("The book is available. Issue a loan instead of reserving it.");
        if (reservations.stream().anyMatch(r -> r.isbn().equals(book.isbn()) && r.memberId().equals(member.memberId())))
            throw new DuplicateEntityException("This member already has a pending reservation for " + book.isbn() + ".");
        if (activeLoans.values().stream().anyMatch(l -> l.isbn().equals(book.isbn()) && l.memberId().equals(member.memberId())))
            throw new ItemUnavailableException("This member already holds the book.");
        // Preserve known TSA2 behavior: check duration/loan limits only when a loan is actually issued.
        Reservation next = new Reservation("R" + nextReservationNumber, book.isbn(), member.memberId(), today(), requestedDays);
        reservations.add(next); nextReservationNumber++;
        return next;
    }
    public synchronized Optional<LoanRecord> processNextReservation(String isbn, String loanId, LocalDate issuedOn, int days) throws LibraryException {
        LibraryBook book = requireBook(isbn);
        Optional<Reservation> first = firstReservation(book.isbn());
        if (first.isEmpty()) return Optional.empty();
        if (checkedOutIsbns.contains(book.isbn())) throw new ItemUnavailableException("Return " + book.isbn() + " before processing the queue.");
        Member member = requireMember(first.get().memberId());
        LoanRecord next = prepareLoan(loanId, book, member, issuedOn, days);
        // Iterator removes this book's first reservation without disturbing unrelated ISBN queues.
        Iterator<Reservation> it = reservations.iterator();
        while (it.hasNext()) {
            if (it.next().reservationId().equals(first.get().reservationId())) { it.remove(); break; }
        }
        commitLoan(next);
        return Optional.of(next);
    }
    public synchronized Optional<LoanRecord> processNextReservation(String isbn, String loanId, int days) throws LibraryException {
        return processNextReservation(isbn, loanId, today(), days);
    }
    public synchronized BigDecimal estimateLateFee(String memberId, int lateDays) throws EntityNotFoundException {
        Member member = requireMember(memberId);
        if (lateDays < 0) throw new IllegalArgumentException("Late days cannot be negative.");
        return policy.forType(member.type()).dailyFine().multiply(BigDecimal.valueOf(lateDays)).setScale(2, RoundingMode.HALF_UP);
    }
    public synchronized CirculationSummary summary(LocalDate asOf) {
        Objects.requireNonNull(asOf);
        Map<MembershipType, Long> byType = new EnumMap<>(MembershipType.class);
        for (MembershipType type : MembershipType.values()) byType.put(type, 0L);
        for (LoanRecord loan : activeLoans.values()) byType.merge(members.get(loan.memberId()).type(), 1L, Long::sum);
        BigDecimal fine = history.stream().map(l -> l.estimatedFine(asOf)).reduce(new BigDecimal("0.00"), BigDecimal::add);
        return new CirculationSummary(booksByStatus(BookStatus.AVAILABLE).size(), checkedOutIsbns.size(),
            booksByStatus(BookStatus.RESERVED).size(), activeLoans.size(), reservations.size(), byType, fine);
    }
    public synchronized StateSnapshot snapshot() {
        return new StateSnapshot(books, members, activeLoans, List.copyOf(reservations), checkedOutIsbns, history, nextReservationNumber);
    }
    public synchronized void assertConsistent() {
        Set<String> activeIsbns = new HashSet<>(); Set<String> loanIds = new HashSet<>();
        for (LoanRecord loan : history) if (!loanIds.add(loan.loanId())) throw new IllegalStateException("Duplicate history loan ID.");
        for (LoanRecord loan : activeLoans.values()) {
            if (!activeIsbns.add(loan.isbn()) || !books.containsKey(loan.isbn()) || !members.containsKey(loan.memberId()) || loan.returnedOn() != null || !history.contains(loan))
                throw new IllegalStateException("Invalid active-loan relationship.");
        }
        if (!activeIsbns.equals(checkedOutIsbns)) throw new IllegalStateException("ISBN set differs from active loans.");
        for (LoanRecord loan : history) if ((loan.returnedOn() == null) != activeLoans.containsKey(loan.loanId())) throw new IllegalStateException("History and active map differ.");
        Set<String> reservationKeys = new HashSet<>(); long previousNumber = 0;
        for (Reservation r : reservations) {
            if (!books.containsKey(r.isbn()) || !members.containsKey(r.memberId()) || !reservationKeys.add(r.isbn() + ":" + r.memberId())) throw new IllegalStateException("Invalid reservation.");
            long number = Long.parseLong(r.reservationId().substring(1));
            if (number <= previousNumber || number >= nextReservationNumber) throw new IllegalStateException("Reservation order changed.");
            previousNumber = number;
        }
        for (LibraryBook book : books.values()) {
            BookStatus expected = activeIsbns.contains(book.isbn()) ? BookStatus.CHECKED_OUT : firstReservation(book.isbn()).isPresent() ? BookStatus.RESERVED : BookStatus.AVAILABLE;
            if (book.status() != expected) throw new IllegalStateException("Book status is out of sync: " + book.isbn());
        }
    }
    private LibraryBook requireBook(String isbn) throws EntityNotFoundException {
        LibraryBook value = books.get(LibraryBook.key(isbn));
        if (value == null) throw new EntityNotFoundException("No book found for ISBN " + isbn + "."); return value;
    }
    private Member requireMember(String id) throws EntityNotFoundException {
        Member value = members.get(LibraryBook.key(id));
        if (value == null) throw new EntityNotFoundException("No member found for ID " + id + "."); return value;
    }

    /** Reconstruct immutable values from relational rows; derived indexes are never persisted separately. */
    public static LibraryService restore(Clock clock,CirculationPolicy policy,List<LibraryBook> bookRows,List<Member> memberRows,List<LoanRecord> loans,List<Reservation> queue,long next){
        LibraryService s=new LibraryService(clock,policy);
        for(var b:bookRows)if(s.books.putIfAbsent(b.isbn(),b)!=null)throw new IllegalStateException("Duplicate stored ISBN.");
        for(var m:memberRows)if(s.members.putIfAbsent(m.memberId(),m)!=null)throw new IllegalStateException("Duplicate stored member.");
        s.history.addAll(loans);for(var l:loans)if(l.returnedOn()==null){s.activeLoans.put(l.loanId(),l);s.checkedOutIsbns.add(l.isbn());}
        s.reservations.addAll(queue);s.nextReservationNumber=next;s.assertConsistent();return s;
    }
    public synchronized void updateBook(String isbn,String title,String author)throws LibraryException{
        LibraryBook old=requireBook(isbn);books.put(old.isbn(),new LibraryBook(old.isbn(),title,author,old.status()));
    }
    public synchronized void updateMember(String id,String name,MembershipType type)throws LibraryException{
        Member old=requireMember(id);
        if(old.type()!=type&&(history.stream().anyMatch(l->l.memberId().equals(old.memberId())&&l.returnedOn()==null)||reservations.stream().anyMatch(r->r.memberId().equals(old.memberId()))))throw new InvalidLoanRequestException("Return active loans and cancel reservations before changing membership type.");
        members.put(old.memberId(),new Member(old.memberId(),name,type));
    }
    public synchronized void removeBook(String isbn)throws LibraryException{
        LibraryBook b=requireBook(isbn);
        if(history.stream().anyMatch(l->l.isbn().equals(b.isbn()))||reservations.stream().anyMatch(r->r.isbn().equals(b.isbn())))throw new ItemUnavailableException("Keep books referenced by circulation history. Only unused catalog entries can be deleted.");
        books.remove(b.isbn());
    }
    public synchronized void removeMember(String id)throws LibraryException{
        Member m=requireMember(id);
        if(history.stream().anyMatch(l->l.memberId().equals(m.memberId()))||reservations.stream().anyMatch(r->r.memberId().equals(m.memberId())))throw new ItemUnavailableException("Keep members referenced by circulation history. Only unused members can be deleted.");
        members.remove(m.memberId());
    }
    public synchronized Reservation cancelReservation(String id)throws LibraryException{
        String key=LibraryBook.key(id);
        Reservation r=reservations.stream().filter(x->x.reservationId().equals(key)).findFirst().orElseThrow(()->new EntityNotFoundException("Reservation not found. Refresh the queue."));
        reservations.remove(r);LibraryBook b=requireBook(r.isbn());
        if(b.status()!=BookStatus.CHECKED_OUT)books.put(b.isbn(),b.withStatus(firstReservation(b.isbn()).isPresent()?BookStatus.RESERVED:BookStatus.AVAILABLE));
        return r;
    }
    private Optional<Reservation> firstReservation(String isbn) { return reservations.stream().filter(r -> r.isbn().equals(isbn)).findFirst(); }
    private LoanRecord prepareLoan(String id, LibraryBook book, Member member, LocalDate issuedOn, int days) throws LibraryException {
        String key = LibraryBook.key(id); Objects.requireNonNull(issuedOn, "issuedOn");
        if (history.stream().anyMatch(l -> l.loanId().equals(key))) throw new DuplicateEntityException("Loan ID " + key + " has already been used.");
        MembershipPolicy terms = policy.forType(member.type());
        if (days < 1) throw new IllegalArgumentException("Loan days must be positive.");
        if (days > terms.maxLoanDays()) throw new LoanLimitExceededException(member.type() + " may borrow for at most " + terms.maxLoanDays() + " days.");
        long count = activeLoans.values().stream().filter(l -> l.memberId().equals(member.memberId())).count();
        if (count >= terms.maxActiveLoans()) throw new LoanLimitExceededException("Member " + member.memberId() + " has reached the " + terms.maxActiveLoans() + "-loan limit. Return a book first.");
        try { return new LoanRecord(key, book.isbn(), member.memberId(), issuedOn, issuedOn.plusDays(days), null, terms.dailyFine()); }
        catch (DateTimeException cause) { throw new InvalidLoanRequestException("The due date is outside the supported calendar.", cause); }
    }
    private void commitLoan(LoanRecord next) {
        books.put(next.isbn(), books.get(next.isbn()).withStatus(BookStatus.CHECKED_OUT));
        activeLoans.put(next.loanId(), next); checkedOutIsbns.add(next.isbn()); history.add(next);
    }
}
