package bookbridge.ui;

import desktop.ui.DesktopWindow;
import bookbridge.dao.LibraryDao;
import bookbridge.model.*;
import bookbridge.service.LibraryService;
import bookbridge.service.BorrowRequestGateway;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Comparator;
import java.util.Locale;

public final class BookWindow extends DesktopWindow {
    private static final long serialVersionUID=1L;
    private final transient LibraryDao dao=new LibraryDao();
    private final DefaultTableModel books=model("ISBN","Title","Author","Status");
    private final DefaultTableModel members=model("Member ID","Name","Membership");
    private final DefaultTableModel loans=model("Loan ID","ISBN","Member","Issued","Due","Returned","Status","Fine (PHP)");
    private final DefaultTableModel reservations=model("Reservation","ISBN","Member","Requested","Days");
    private final JTable bookTable=table(books), memberTable=table(members), loanTable=table(loans), queueTable=table(reservations);
    private final JTextField isbn=new JTextField(),title=new JTextField(),author=new JTextField();
    private final JTextField memberId=new JTextField(),memberName=new JTextField();
    private final JComboBox<MembershipType> membership=new JComboBox<>(MembershipType.values());
    private final JTextField loanId=new JTextField(),loanIsbn=new JTextField(),borrower=new JTextField(),query=new JTextField();
    private final JSpinner days=new JSpinner(new SpinnerNumberModel(7,1,30,1)),lateDays=new JSpinner(new SpinnerNumberModel(0,0,10000,1));
    private final JComboBox<String> bookFilter=new JComboBox<>(new String[]{"All books","AVAILABLE","CHECKED_OUT","RESERVED"});
    private final JComboBox<String> loanFilter=new JComboBox<>(new String[]{"All loans","ACTIVE","OVERDUE","RETURNED"});
    private final JTextArea report=new JTextArea();
    private transient LibraryService view;

    public BookWindow(){
        super("BookBridge | DW21");
        JPanel top=new JPanel(new GridLayout(2,3,6,6));top.add(new JLabel("Search IDs, titles, authors, or names"));top.add(bookFilter);top.add(loanFilter);top.add(query);button(top,"Search / apply filters",this::filter);button(top,"Refresh all",this::refresh);body.add(top,BorderLayout.NORTH);
        JTabbedPane tabs=new JTabbedPane();body.add(tabs,BorderLayout.CENTER);
        JPanel catalog=form();field(catalog,"ISBN / catalog ID",isbn);field(catalog,"Title",title);field(catalog,"Author",author);
        button(catalog,"Add book",()->catalogAction("add"));button(catalog,"Save book details",()->catalogAction("update"));button(catalog,"Delete book",()->catalogAction("delete"));
        tabs.addTab("Catalog",panel(catalog,bookTable));
        JPanel people=form();field(people,"Member ID",memberId);field(people,"Full name",memberName);field(people,"Membership",membership);
        button(people,"Register member",()->memberAction("add"));button(people,"Save member details",()->memberAction("update"));button(people,"Delete member",()->memberAction("delete"));
        tabs.addTab("Members",panel(people,memberTable));
        JPanel circulation=form();field(circulation,"New loan ID / selected loan",loanId);field(circulation,"ISBN",loanIsbn);field(circulation,"Member ID",borrower);field(circulation,"Requested / confirmed days",days);field(circulation,"Late days for quote",lateDays);
        button(circulation,"Issue loan",()->circulate("issue"));button(circulation,"Return loan",()->circulate("return"));button(circulation,"Reserve unavailable book",()->circulate("reserve"));button(circulation,"Process next for ISBN",()->circulate("next"));button(circulation,"Cancel selected reservation",this::cancel);button(circulation,"Quote late fee",this::quote);button(circulation,"Submit request (auto reserve)",this::submitRequest);
        JPanel circulationPanel=new JPanel(new BorderLayout(8,8));JPanel side=new JPanel(new BorderLayout());side.add(circulation,BorderLayout.NORTH);side.setPreferredSize(new Dimension(380,500));circulationPanel.add(side,BorderLayout.WEST);
        JSplitPane tables=new JSplitPane(JSplitPane.VERTICAL_SPLIT,new JScrollPane(loanTable),new JScrollPane(queueTable));tables.setResizeWeight(.6);tables.setBorder(BorderFactory.createTitledBorder("Loan history (top) / pending reservations (bottom)"));circulationPanel.add(tables,BorderLayout.CENTER);tabs.addTab("Circulation and queue",circulationPanel);
        report.setEditable(false);report.setFont(new Font(Font.MONOSPACED,Font.PLAIN,14));report.setMargin(new Insets(16,16,16,16));tabs.addTab("Circulation report",new JScrollPane(report));
        bookTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&bookTable.getSelectedRow()>=0){int i=bookTable.convertRowIndexToModel(bookTable.getSelectedRow());isbn.setText(books.getValueAt(i,0).toString());title.setText(books.getValueAt(i,1).toString());author.setText(books.getValueAt(i,2).toString());loanIsbn.setText(isbn.getText());}});
        memberTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&memberTable.getSelectedRow()>=0){int i=memberTable.convertRowIndexToModel(memberTable.getSelectedRow());memberId.setText(members.getValueAt(i,0).toString());memberName.setText(members.getValueAt(i,1).toString());membership.setSelectedItem(MembershipType.valueOf(members.getValueAt(i,2).toString()));borrower.setText(memberId.getText());}});
        loanTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&loanTable.getSelectedRow()>=0){int i=loanTable.convertRowIndexToModel(loanTable.getSelectedRow());loanId.setText(loans.getValueAt(i,0).toString());loanIsbn.setText(loans.getValueAt(i,1).toString());borrower.setText(loans.getValueAt(i,2).toString());}});
        queueTable.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&queueTable.getSelectedRow()>=0){int i=queueTable.convertRowIndexToModel(queueTable.getSelectedRow());loanIsbn.setText(reservations.getValueAt(i,1).toString());borrower.setText(reservations.getValueAt(i,2).toString());days.setValue(reservations.getValueAt(i,4));}});
        runTask("Ready. Register members and catalog books to begin.",()->{dao.initialize();return dao.read();},this::display);
    }
    private static JPanel panel(JPanel editor,JTable table){JPanel p=new JPanel(new BorderLayout(8,8));JPanel side=new JPanel(new BorderLayout());side.add(editor,BorderLayout.NORTH);side.setPreferredSize(new Dimension(340,400));p.add(side,BorderLayout.WEST);p.add(new JScrollPane(table),BorderLayout.CENTER);return p;}
    private void catalogAction(String action){String id=isbn.getText(),t=title.getText(),a=author.getText();if(action.equals("delete")&&!confirm("Delete catalog entry "+id+"? Entries with history are protected."))return;runTask("Catalog saved.",()->dao.change(s->{switch(action){case "add"->s.addBook(new LibraryBook(id,t,a));case "update"->s.updateBook(id,t,a);case "delete"->s.removeBook(id);default->throw new IllegalArgumentException("Unknown action.");}}),this::display);}
    private void memberAction(String action){String id=memberId.getText(),n=memberName.getText();MembershipType type=(MembershipType)membership.getSelectedItem();if(action.equals("delete")&&!confirm("Delete member "+id+"? Members with history are protected."))return;runTask("Member saved.",()->dao.change(s->{switch(action){case "add"->s.registerMember(new Member(id,n,type));case "update"->s.updateMember(id,n,type);case "delete"->s.removeMember(id);default->throw new IllegalArgumentException("Unknown action.");}}),this::display);}
    private void circulate(String action){String id=loanId.getText(),b=loanIsbn.getText(),m=borrower.getText();int d=(Integer)days.getValue();if(action.equals("return")&&!confirm("Return loan "+id+" using today's date?"))return;runTask(action.equals("next")?"Queue checked; next eligible reservation issued if present.":"Circulation saved.",()->dao.change(s->{switch(action){case "issue"->s.issueLoan(id,b,m,d);case "return"->s.returnBook(id);case "reserve"->s.reserveBook(b,m,d);case "next"->s.processNextReservation(b,id,d);default->throw new IllegalArgumentException("Unknown action.");}}),this::display);}
    private void cancel(){if(queueTable.getSelectedRow()<0){inputError(new IllegalArgumentException("Select a reservation in the lower table."));return;}String id=reservations.getValueAt(queueTable.convertRowIndexToModel(queueTable.getSelectedRow()),0).toString();if(confirm("Cancel reservation "+id+"?"))runTask("Reservation cancelled.",()->dao.change(s->s.cancelReservation(id)),this::display);}
    private void quote(){String m=borrower.getText();int late=(Integer)lateDays.getValue();runTask("Fee quote calculated; no payment recorded.",()->{var s=dao.read();return s.estimateLateFee(m,late);},fee->JOptionPane.showMessageDialog(this,"Estimated fee for "+late+" late days: PHP "+fee));}
    private record Submission(LibraryService state,BorrowRequestGateway.Response response){}
    private void submitRequest(){
        String id=loanId.getText(),b=loanIsbn.getText(),m=borrower.getText();int d=(Integer)days.getValue(),late=(Integer)lateDays.getValue();
        runTask("Request assessed. See its outcome and fee estimate.",()->{
            var result=new java.util.concurrent.atomic.AtomicReference<BorrowRequestGateway.Response>();
            var state=dao.change(s->result.set(new BorrowRequestGateway(s).request(id,b,m,d,late)));
            return new Submission(state,result.get());
        },result->{display(result.state());var response=result.response();JOptionPane.showMessageDialog(this,response.outcome()+": "+response.message()+"\nReference: "+response.reference()+"\nEstimated fee: PHP "+response.estimatedFine());});
    }
    private void refresh(){query.setText("");bookFilter.setSelectedIndex(0);loanFilter.setSelectedIndex(0);runTask("Loaded committed records.",()->{dao.initialize();return dao.read();},this::display);}
    private void display(LibraryService s){view=s;filter();}
    private boolean matches(String text){return text.toLowerCase(Locale.ROOT).contains(query.getText().strip().toLowerCase(Locale.ROOT));}
    private void filter(){
        books.setRowCount(0);members.setRowCount(0);loans.setRowCount(0);reservations.setRowCount(0);if(view==null)return;
        for(var b:view.listBooks().stream().sorted(Comparator.comparing(LibraryBook::title).thenComparing(LibraryBook::isbn)).toList())if(matches(b.isbn()+" "+b.title()+" "+b.author())&&(bookFilter.getSelectedIndex()==0||b.status().name().equals(bookFilter.getSelectedItem())))books.addRow(new Object[]{b.isbn(),b.title(),b.author(),b.status()});
        for(var m:view.listMembers().stream().sorted(Comparator.comparing(Member::fullName).thenComparing(Member::memberId)).toList())if(matches(m.memberId()+" "+m.fullName()+" "+m.type()))members.addRow(new Object[]{m.memberId(),m.fullName(),m.type()});
        for(var l:view.loanHistory().stream().sorted(Comparator.comparing((LoanRecord l)->!l.isOverdue(view.today())).thenComparing(LoanRecord::dueOn).thenComparing(LoanRecord::loanId)).toList())if(matches(l.loanId()+" "+l.isbn()+" "+l.memberId())&&(loanFilter.getSelectedIndex()==0||l.status(view.today()).name().equals(loanFilter.getSelectedItem())))loans.addRow(new Object[]{l.loanId(),l.isbn(),l.memberId(),l.issuedOn(),l.dueOn(),l.returnedOn(),l.status(view.today()),l.estimatedFine(view.today())});
        for(var r:view.pendingReservations())if(matches(r.reservationId()+" "+r.isbn()+" "+r.memberId()))reservations.addRow(new Object[]{r.reservationId(),r.isbn(),r.memberId(),r.requestedOn(),r.requestedDays()});
        var s=view.summary(view.today());report.setText("BOOKBRIDGE CIRCULATION REPORT\nAs of "+view.today()+" (system clock)\n\nAvailable books: "+s.availableBooks()+"\nChecked out: "+s.checkedOutBooks()+"\nReserved for waiting members: "+s.reservedBooks()+"\nActive loans: "+s.activeLoans()+"\nPending reservations: "+s.pendingReservations()+"\nActive loans by membership: "+s.activeLoansByType()+"\nEstimated fines (PHP): "+s.totalEstimatedFines()+"\n\nPolicy      Active loans   Maximum days   Daily fine\nStudent          2              14          5.00\nFaculty          4              30          2.00\nGuest            1               7         10.00\n\nReturned-loan fees stop on the recorded return date.\nThis report estimates fines; it does not track payment.\nReservations remain FIFO per ISBN even when tables are sorted.\nUse a NEW loan ID when processing a queued reservation.\n\nReports cover all records; search filters affect tables only.");
    }
    @Override protected void clearView(){view=null;books.setRowCount(0);members.setRowCount(0);loans.setRowCount(0);reservations.setRowCount(0);report.setText("View cleared after failure. Refresh to reload committed records.");}
    public static void main(String[]args){SwingUtilities.invokeLater(()->new BookWindow().setVisible(true));}
}
