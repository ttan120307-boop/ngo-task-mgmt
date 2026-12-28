package ngo;

import ngo.db.DBConnection;
import java.sql.*;

/** Connects through JDBC and runs two of the sample queries. */
public class SampleQueries {
    public static void main(String[] args) throws SQLException {
        String openTasks = """
            SELECT task_id, title, status, due_date FROM TASK
            WHERE project_id = ? AND status IN ('TODO', 'IN_PROGRESS')
            ORDER BY due_date""";
        String teamLoad = """
            SELECT tm.team_name, COUNT(*) AS tasks, SUM(t.estimated_hours) AS hours
            FROM TEAM tm JOIN TASK t ON t.team_id = tm.team_id
            GROUP BY tm.team_id, tm.team_name
            HAVING COUNT(*) >= ? ORDER BY hours DESC LIMIT 3""";

        try (Connection con = DBConnection.getConnection()) {
            System.out.println("Connected to " + con.getCatalog());
            try (PreparedStatement ps = con.prepareStatement(openTasks)) {
                ps.setInt(1, 5);
                try (ResultSet rs = ps.executeQuery()) {
                    System.out.println("Open tasks of project 5:");
                    while (rs.next()) {
                        System.out.printf("  %d | %s | %s | %s%n", rs.getInt("task_id"),
                            rs.getString("title"), rs.getString("status"), rs.getDate("due_date"));
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(teamLoad)) {
                ps.setInt(1, 4);
                try (ResultSet rs = ps.executeQuery()) {
                    System.out.println("Busiest teams (4 tasks or more):");
                    while (rs.next()) {
                        System.out.printf("  %s | %d tasks | %s h%n", rs.getString(1), rs.getInt(2), rs.getBigDecimal(3));
                    }
                }
            }
        }
    }
}
