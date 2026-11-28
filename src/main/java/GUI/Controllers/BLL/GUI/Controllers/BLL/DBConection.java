package GUI.Controllers.BLL.GUI.Controllers.BLL;

import GUI.Controllers.BLL.GUI.Controllers.DAL.DBConnector;

import java.sql.SQLException;

public class DBConection {
    public static void setConnection() throws SQLException {
        DBConnector.connectDb();
    }
}
