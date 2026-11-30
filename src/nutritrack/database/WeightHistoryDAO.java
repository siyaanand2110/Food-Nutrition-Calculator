package nutritrack.database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import nutritrack.model.WeightHistory;

/** Every read/update/delete is constrained by both the record and current user ID. */
public class WeightHistoryDAO {
    public List<WeightHistory> findByUser(int userId) {
        requireUser(userId); List<WeightHistory> rows = new ArrayList<>();
        String sql = "SELECT weight_id,user_id,weight,recorded_date FROM weight_history WHERE user_id=? ORDER BY recorded_date DESC,weight_id DESC";
        try (Connection c=DBConnection.getConnection(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setInt(1,userId); try(ResultSet r=p.executeQuery()) { while(r.next()) rows.add(new WeightHistory(r.getInt(1),r.getInt(2),r.getDouble(3),r.getDate(4).toLocalDate())); }
            return rows;
        } catch(SQLException e) { throw new IllegalStateException("Could not load weight history from MySQL: " + e.getMessage(),e); }
    }
    public List<WeightHistory> findByUser(int userId, LocalDate recordedDate) {
        requireUser(userId); if(recordedDate==null)return findByUser(userId);
        List<WeightHistory> rows=new ArrayList<>();
        String sql="SELECT weight_id,user_id,weight,recorded_date FROM weight_history WHERE user_id=? AND recorded_date=? ORDER BY weight_id DESC";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,userId);p.setDate(2,Date.valueOf(recordedDate));try(ResultSet r=p.executeQuery()){while(r.next())rows.add(new WeightHistory(r.getInt(1),r.getInt(2),r.getDouble(3),r.getDate(4).toLocalDate()));}return rows;
        }catch(SQLException e){throw new IllegalStateException("Could not filter weight history from MySQL: "+e.getMessage(),e);}
    }
    public boolean insert(int userId,double weight,LocalDate date) {
        requireUser(userId); validate(weight,date);
        String sql="INSERT INTO weight_history(user_id,weight,recorded_date) VALUES(?,?,?)";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)) { p.setInt(1,userId);p.setDouble(2,weight);p.setDate(3,Date.valueOf(date));return p.executeUpdate()==1; }
        catch(SQLException e){throw new IllegalStateException("Could not save weight record to MySQL: "+e.getMessage(),e);}
    }
    public boolean update(int userId,int weightId,double weight,LocalDate date) {
        requireUser(userId); validate(weight,date); if(weightId<=0) throw new IllegalArgumentException("Select a valid weight record.");
        String sql="UPDATE weight_history SET weight=?,recorded_date=? WHERE weight_id=? AND user_id=?";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setDouble(1,weight);p.setDate(2,Date.valueOf(date));p.setInt(3,weightId);p.setInt(4,userId);return p.executeUpdate()==1;}
        catch(SQLException e){throw new IllegalStateException("Could not update weight record: "+e.getMessage(),e);}
    }
    public boolean delete(int userId,int weightId) {
        requireUser(userId); if(weightId<=0) throw new IllegalArgumentException("Select a valid weight record.");
        String sql="DELETE FROM weight_history WHERE weight_id=? AND user_id=?";
        try(Connection c=DBConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,weightId);p.setInt(2,userId);return p.executeUpdate()==1;}
        catch(SQLException e){throw new IllegalStateException("Could not delete weight record: "+e.getMessage(),e);}
    }
    private static void requireUser(int id){if(id<=0)throw new IllegalArgumentException("A signed-in user is required.");}
    private static void validate(double weight,LocalDate date){if(!Double.isFinite(weight)||weight<=0||weight>500)throw new IllegalArgumentException("Weight must be greater than 0 and no more than 500 kg.");if(date==null)throw new IllegalArgumentException("Recorded date is required.");}
}
