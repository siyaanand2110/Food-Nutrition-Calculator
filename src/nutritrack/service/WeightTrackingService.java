package nutritrack.service;

import java.time.LocalDate;
import java.util.List;
import nutritrack.database.WeightHistoryDAO;
import nutritrack.model.WeightHistory;

/** Validates and delegates user-owned weight history operations. */
public class WeightTrackingService {
    private final WeightHistoryDAO dao;
    public WeightTrackingService() { this(new WeightHistoryDAO()); }
    public WeightTrackingService(WeightHistoryDAO dao) { this.dao = dao; }
    public List<WeightHistory> getHistory(int userId) { return dao.findByUser(userId); }
    public List<WeightHistory> getHistory(int userId,LocalDate date) { return dao.findByUser(userId,date); }
    public boolean add(int userId,double kg,double heightCm,LocalDate date) { return dao.insert(userId,kg,heightCm,date); }
    public boolean update(int userId,int weightId,double kg,double heightCm,LocalDate date) { return dao.update(userId,weightId,kg,heightCm,date); }
    /** Compatibility for existing desktop screens that only collect weight. */
    public boolean add(int userId,double kg,LocalDate date) { return dao.insert(userId,kg,date); }
    /** Compatibility for existing desktop screens; saved heights are preserved and BMI recalculated. */
    public boolean update(int userId,int weightId,double kg,LocalDate date) { return dao.update(userId,weightId,kg,date); }
    public boolean delete(int userId,int weightId) { return dao.delete(userId,weightId); }
}
