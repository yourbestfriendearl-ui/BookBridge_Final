package desktop.dao;

import java.sql.*;
import java.nio.file.*;
import java.io.IOException;
/** Serialized snapshot transactions suit a small single-process coursework database. */
public abstract class JdbcStore<S> {
    @FunctionalInterface public interface Work<S>{void apply(S service)throws Exception;}
    private final String url;
    protected JdbcStore(String defaultName){
        this.url=System.getProperty("app.db.url",System.getenv().getOrDefault("APP_DB_URL","jdbc:h2:./data/"+defaultName+";LOCK_TIMEOUT=3000"));
    }
    protected JdbcStore(String url,boolean test){this.url=url;}
    public final synchronized void initialize()throws PersistenceException{
        try{
            Class.forName("org.h2.Driver");Files.createDirectories(Path.of("data"));
            String schema=Files.readString(Path.of("schema.sql"));
            try(Connection c=connection()){
                for(String statement:schema.split(";")){if(!statement.isBlank())try(PreparedStatement p=c.prepareStatement(statement)){p.execute();}}
            }
        }catch(SQLException|IOException|ClassNotFoundException e){throw failure(e);}
    }
    protected Connection connection()throws SQLException{
        return DriverManager.getConnection(url,System.getenv().getOrDefault("APP_DB_USER","sa"),System.getenv().getOrDefault("APP_DB_PASSWORD",""));
    }
    public final S read()throws Exception{return transaction(null);}
    public final S change(Work<S> work)throws Exception{java.util.Objects.requireNonNull(work);return transaction(work);}
    private synchronized S transaction(Work<S> work)throws Exception{
        try(Connection c=connection()){
            c.setAutoCommit(false);
            try{
                long revision;
                try(PreparedStatement p=c.prepareStatement("SELECT revision FROM app_state WHERE id=1 FOR UPDATE");ResultSet r=p.executeQuery()){
                    if(!r.next())throw new SQLException("Schema metadata is missing.");revision=r.getLong(1);
                }
                S state=load(c);
                if(work!=null){
                    work.apply(state);
                    if(Thread.currentThread().isInterrupted())throw new InterruptedException("Interrupted before persistence; changes rolled back.");
                    save(c,state);
                    try(PreparedStatement p=c.prepareStatement("UPDATE app_state SET revision=revision+1 WHERE id=1 AND revision=?")){p.setLong(1,revision);one(p);}
                }
                if(Thread.currentThread().isInterrupted())throw new InterruptedException("Operation interrupted before commit; no changes saved.");
                c.commit();return state;
            }catch(Exception original){
                // Boundary deliberately catches arbitrary domain callbacks so EVERY failure rolls back.
                // Preserve the original typed failure and retain rollback failure as suppressed evidence.
                try{c.rollback();}catch(SQLException rollback){original.addSuppressed(rollback);}
                if(original instanceof SQLException sql)throw failure(sql);
                throw original;
            }
        }catch(SQLException e){throw failure(e);}
    }
    protected abstract S load(Connection c)throws Exception;
    protected abstract void save(Connection c,S state)throws SQLException;
    protected static void one(PreparedStatement p)throws SQLException{if(p.executeUpdate()!=1)throw new SQLException("Expected exactly one affected row.");}
    protected static void clear(Connection c,String trustedSql)throws SQLException{try(PreparedStatement p=c.prepareStatement(trustedSql)){p.executeUpdate();}}
    private static PersistenceException failure(Exception e){return new PersistenceException("Database unavailable or rejected the operation. Check the JDBC driver, database path, permissions, and whether another app instance holds the file. Close the other instance, then Refresh. Details: "+e.getMessage(),e);}
}
