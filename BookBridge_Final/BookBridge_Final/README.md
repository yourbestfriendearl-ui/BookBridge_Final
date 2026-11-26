# BookBridge Final

## Our group

Earl Christian Velasquez
John Joseph Cuaresma
Patrick Andrei Agosto
Section: DW21
Professor: Sir Tio Christopher Rene

## Getting started

Extract the whole BookBridge_Final folder first. We use Java 21 and plain Swing with an embedded H2 database. Install JDK 21 to rebuild or run tests; the included JAR needs a Java 21 runtime.

Windows: double-click run.bat. Linux/macOS: open a terminal in this folder and run sh run.sh. The first run downloads H2 2.3.232 into lib, then opens the desktop app. Internet is needed once for that driver.

The H2 binary is not bundled: its download was blocked by HTTP 403 in the build environment. If automatic setup fails, download h2-2.3.232.jar from the official Maven Central URL in lib/DEPENDENCY.txt and place it in lib. Do not rename an HTML error page to .jar.

H2 is our implementation choice for this package; the supplied material does not identify the instructor-approved driver. Confirm that choice before submission. Switching to another database requires a compatible driver, schema and DAO review.

## Database setup and configuration

On first launch, the app executes schema.sql and creates data/bookbridge.mv.db. No separate server or manual schema import is required. Later launches keep the data. The distributed database starts empty.

APP_DB_URL optionally changes the JDBC URL. APP_DB_USER and APP_DB_PASSWORD override the local defaults. The default local account is sa with an empty password. Keep real credentials out of source control. See config.example.txt.

Close the app before copying the data folder for a backup. Keep one desktop instance open for the same file. Do not delete data to fix an error; restore a backup or use a separate database URL for experiments.

## Build and tests

Windows: build.bat, test-service.bat, then test-database.bat. Linux/macOS: sh build.sh, sh test-service.sh, then sh test-database.sh. A JDK is required. All source is included under src; tools/Build.java uses the Java compiler API and creates dist/BookBridge_Final.jar.

Build completed with -Xlint:all -Werror. 24 service cases passed. The database tests could not start without H2, and the Swing screens have not been exercised on a graphical desktop here. The test report labels these checks as pending; it does not claim acceptance-suite completion.

## Try the main workflow

Register S1 as STUDENT and S2 as GUEST. Add catalog book B1. In Circulation, issue L1 for B1/S1 for 7 days. Reserve B1 for S2, return L1, then process the next reservation using a NEW loan ID L2 and 7 confirmed days. S2 should receive B1. Refresh, close, and reopen to verify persistence locally. Select the reservation table before cancelling a reservation.

## How the application behaves

Student/faculty/guest durations and daily fees follow TSA2: 14/30/7 days and PHP 5/2/10. Active-loan caps 2/4/1 come from the supplied TSA3. Reservations are FIFO per ISBN. History-linked books and members cannot be deleted; membership changes wait until active loans and reservations are cleared. The fee report is an estimate, not payment tracking.

Database work runs in SwingWorker. Controls are disabled while an operation is active, and closing waits for the operation to finish. Each change locks the metadata row, loads the committed service state, validates, writes within a transaction, and commits before the UI displays it. A failure clears the visible tables and asks for Refresh; it does not display an uncommitted change.

## Troubleshooting

Java is not recognized: install Java 21, reopen the terminal, and check java -version. Compiler unavailable: install a JDK rather than only a runtime. Driver missing: run setup-driver.bat or sh setup-driver.sh.

Database unavailable: close another app using the same file, verify APP_DB_URL and directory permissions, then Refresh. Invalid input: correct the field or choose a valid transition. Duplicate ID: use a new ID. Empty queue: no action is necessary. After a failed operation, Refresh reloads committed records.

## Submission notes

documents contains the test report, traceability matrix, diagrams, reflection and declarations. milestone_evidence retains the supplied earlier archives. We added the missing CampusConnect TSA3 before integrating its final app.

No TSA4 archive was supplied. Per the requested scope, the Swing/JDBC work is newly implemented in this final release and is not presented as previously assessed TSA4 evidence. Instructor acceptance of that continuity gap is still needed. See AI_USE_LOG.md for assistance disclosure. Each member should review the code, complete the local checks and sign their own declaration.
