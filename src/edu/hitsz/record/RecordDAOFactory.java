package edu.hitsz.record;

public class RecordDAOFactory {
    private static final RecordDAO INSTANCE = new RecordDAOImpl();

    public static RecordDAO getInstance(){ return INSTANCE; }

}
