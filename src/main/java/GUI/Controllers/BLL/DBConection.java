package GUI.Controllers.BLL;

import GUI.Controllers.DAL.DBConnector;

import java.sql.SQLException;

public class DBConection {
    public static void setConnection() throws SQLException {
        DBConnector.connectDb();
    }
}
