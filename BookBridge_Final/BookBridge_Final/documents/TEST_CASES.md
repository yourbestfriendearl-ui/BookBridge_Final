24 service tests executed and passed. Evidence: evidence/service-tests.txt and evidence/compile.log. Fixtures and assertions are in src/test/java/bookbridge/test/ServiceTest.java. 15 JDBC cases are supplied but NOT executed: H2 download returned HTTP 403. No GUI acceptance or instructor defense is claimed. This is not an all-green acceptance report.

B01 | actual TSA2 duration and fee policies
Expected: 14/30/7 day limits; two late days cost PHP 10/4/20 for student/faculty/guest.
Status: PASS - executed

B02 | duplicate book and member unchanged
Expected: Duplicate ISBN and member ID are rejected; entire snapshot stays equal.
Status: PASS - executed

B03 | issue and unavailable rejection
Expected: Second issue of checked-out B1 is rejected without mutation.
Status: PASS - executed

B04 | loan-day boundary rejection
Expected: Guest 8-day loan rejected; 7-day loan accepted.
Status: PASS - executed

B05 | active loan limit
Expected: Third student loan rejected; B3 remains AVAILABLE.
Status: PASS - executed

B06 | repeated return rejected with history preserved
Expected: Second return rejected; returned history is unchanged.
Status: PASS - executed

B07 | reservation FIFO after return
Expected: S2 receives the first queued loan; F1 remains next.
Status: PASS - executed

B08 | failed queue handoff preserves head
Expected: Guest 30-day handoff fails and retains the reservation at the head.
Status: PASS - executed

B09 | cancel last reservation releases reserved book
Expected: Cancelling the last queue entry releases a RESERVED book.
Status: PASS - executed

B10 | cancel while checked out preserves loan
Expected: Cancelling a reservation never releases a book still CHECKED_OUT.
Status: PASS - executed

B11 | empty queue and missing entities
Expected: Empty queue returns empty; missing reservation raises not-found.
Status: PASS - executed

B12 | duplicate reservation and self-reservation
Expected: Duplicate reservation and reservation by current borrower are rejected.
Status: PASS - executed

B13 | overdue fine freezes on return
Expected: Three overdue student days cost PHP 15; the amount stops increasing after return.
Status: PASS - executed

B14 | catalog member update and protected deletion
Expected: Details update; active membership changes and deletion of history-linked entities fail.
Status: PASS - executed

B15 | delete unused records
Expected: Unused book and member can be removed.
Status: PASS - executed

B16 | search filters and stable loan sort
Expected: Case-insensitive title search, status/type filters, and ID tie sorting match fixtures.
Status: PASS - executed

B17 | aggregate totals
Expected: 5 available, 1 checked out, 1 active faculty loan, 1 pending reservation.
Status: PASS - executed

B18 | defensive immutable snapshot
Expected: Returned collections and snapshot maps cannot be modified.
Status: PASS - executed

B19 | restore preserves state and sequence
Expected: Restoring rows preserves every snapshot value, including reservation sequence.
Status: PASS - executed

B20 | quote-like text stored as literal domain data
Expected: Quote-like title remains literal domain text. This case alone does not prove SQL safety.
Status: PASS - executed

B21 | invalid dates and blank input recover
Expected: Blank key and return-before-issue fail without corrupting state.
Status: PASS - executed

B22 | loan IDs cannot be reused after return
Expected: Returned loan IDs cannot be reused.
Status: PASS - executed

B23 | TSA2 unavailable-before-duration assessment and all-outcome quote
Expected: Unavailable book is reserved before membership duration assessment; rejected requests retain fee quotes.
Status: PASS - executed

B24 | normalized blank keys and global day range rejected
Expected: Hyphen-only normalized key and reservation duration 31 are rejected.
Status: PASS - executed

D01 | schema and catalog member reload
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D02 | prepared SQL literal quotes
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D03 | duplicate transaction rollback
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D04 | issue saves loan book status and indexes
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D05 | unavailable and guest limit unchanged
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D06 | return and repeat recovery
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D07 | reserve return process persists FIFO
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D08 | failed queue handoff preserves reservation
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D09 | cancellation and counter survive reload
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D10 | catalog member edits and deletes
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D11 | protected history deletion rollback
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D12 | SQL constraint failure restores entire snapshot
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D13 | callback and interruption rollback
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D14 | outage has actionable error and cause
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

D15 | separate JVM restart persistence
Expected: Run test-database.bat or sh test-database.sh with the real H2 driver. Assertions are included in DatabaseTest.java.
Status: BLOCKED - not run

M01 | Desktop workflow and confirmations
Expected: Run the README workflow; cancel deletion, verify no change; repeat with confirmation.
Status: PENDING - manual

M02 | EDT responsiveness / outage recovery
Expected: Run an operation, check progress and disabled controls. Test an unreachable database URL, then restore configuration and Refresh.
Status: PENDING - manual

M03 | Close and reopen with saved data
Expected: Verify records and queue order after terminating and relaunching the desktop app.
Status: PENDING - manual

M04 | Live defense and small change
Expected: Explain the layers; modify one rule and rerun relevant tests under instructor supervision.
Status: PENDING - instructor
