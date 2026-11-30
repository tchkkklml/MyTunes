package GUI.Controllers.BLL.BLL;

import GUI.Controllers.BLL.DAL.DBConnector;

import java.sql.SQLException;

public class DBConection {
    public static void setConnection() throws SQLException {
        DBConnector.connectDb();
    }
}
