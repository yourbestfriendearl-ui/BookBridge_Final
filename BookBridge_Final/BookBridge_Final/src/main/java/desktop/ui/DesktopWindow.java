package desktop.ui;

import desktop.dao.PersistenceException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
/** One worker at a time; all component reads/writes stay on the EDT. */
public abstract class DesktopWindow extends JFrame {
    private static final long serialVersionUID=1L;
    protected final JPanel body=new JPanel(new BorderLayout(12,12));
    protected final JLabel feedback=new JLabel("Starting...");
    private final JProgressBar progress=new JProgressBar();
    private boolean busy;
    @FunctionalInterface protected interface Task<T>{T run()throws Exception;}
    // Swing initialization calls inherited methods; the frame is shown only after construction on EDT.
    @SuppressWarnings("this-escape")
    protected DesktopWindow(String title){
        super(title);setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);setSize(1180,760);setMinimumSize(new Dimension(960,640));setLocationByPlatform(true);
        body.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));add(body);
        JPanel footer=new JPanel(new BorderLayout(12,0));footer.add(feedback,BorderLayout.CENTER);progress.setPreferredSize(new Dimension(130,16));footer.add(progress,BorderLayout.EAST);add(footer,BorderLayout.SOUTH);
        addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){if(busy){JOptionPane.showMessageDialog(DesktopWindow.this,"Wait for the current operation to finish before closing.");}else{dispose();}}});
    }
    protected final <T> void runTask(String success,Task<T> task,Consumer<T> render){
        if(busy)return;busy=true;enableTree(body,false);progress.setIndeterminate(true);feedback.setText("Working...");
        new SwingWorker<T,Void>(){
            @Override protected T doInBackground()throws Exception{return task.run();}
            @Override protected void done(){
                try{T result=get();render.accept(result);feedback.setText(success);}
                catch(InterruptedException e){Thread.currentThread().interrupt();clearView();feedback.setText("Interrupted. Refresh before continuing.");}
                catch(ExecutionException e){clearView();Throwable cause=e.getCause();String label=cause instanceof PersistenceException?"Database problem":"Request not completed";feedback.setText(label+". Refresh to reload committed data.");JOptionPane.showMessageDialog(DesktopWindow.this,cause.getMessage(),label,JOptionPane.ERROR_MESSAGE);cause.printStackTrace(System.err);}
                finally{busy=false;progress.setIndeterminate(false);enableTree(body,true);}
            }
        }.execute();
    }
    protected abstract void clearView();
    private static void enableTree(Component c,boolean enabled){c.setEnabled(enabled);if(c instanceof Container container)for(Component child:container.getComponents())enableTree(child,enabled);}
    protected final boolean confirm(String text){return JOptionPane.showConfirmDialog(this,text,"Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
    protected final void inputError(RuntimeException e){JOptionPane.showMessageDialog(this,e.getMessage(),"Check your input",JOptionPane.WARNING_MESSAGE);}
    protected static DefaultTableModel model(String... columns){return new DefaultTableModel(columns,0){private static final long serialVersionUID=1L;@Override public boolean isCellEditable(int row,int col){return false;}};}
    protected static JTable table(DefaultTableModel m){JTable t=new JTable(m);t.setAutoCreateRowSorter(true);t.setRowHeight(27);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.getTableHeader().setReorderingAllowed(false);return t;}
    protected static JPanel form(){JPanel p=new JPanel(new GridLayout(0,2,8,8));p.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));return p;}
    protected static void field(JPanel panel,String label,JComponent input){JLabel l=new JLabel(label);l.setLabelFor(input);panel.add(l);panel.add(input);}
    protected static JButton button(JPanel panel,String text,Runnable action){JButton b=new JButton(text);b.addActionListener(e->action.run());panel.add(b);return b;}
}
