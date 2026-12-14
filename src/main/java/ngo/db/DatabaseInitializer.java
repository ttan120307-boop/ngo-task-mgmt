package ngo.db;

import javax.swing.JOptionPane;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public final class DatabaseInitializer {

    private DatabaseInitializer() { }

    public static void ensureInitialized() {
        // Bước 1: Kết nối vào MySQL Server (không kèm tên DB) để tự tạo schema ngo_task_mgmt nếu chưa có
        try (Connection serverConn = DBConnection.getServerConnection();
             Statement st = serverConn.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS ngo_task_mgmt CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                null,
                "Không thể kết nối MySQL Server!\nVui lòng kiểm tra MySQL đang chạy và mật khẩu trong config/db.properties.\nChi tiết: " + e.getMessage(),
                "Lỗi kết nối Database",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        // Bước 2: Kết nối vào database ngo_task_mgmt và kiểm tra dữ liệu
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement()) {

            boolean hasTasks = false;
            boolean hasAccounts = false;

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM TASK")) {
                if (rs.next() && rs.getInt(1) > 0) hasTasks = true;
            } catch (Exception ignored) { }

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM ACCOUNT")) {
                if (rs.next() && rs.getInt(1) > 0) hasAccounts = true;
            } catch (Exception ignored) { }

            // Nếu đã có đủ bảng và dữ liệu thì bỏ qua
            if (hasTasks && hasAccounts) {
                return;
            }

            // Bước 3: Nạp toàn bộ schema và dữ liệu mẫu từ file tổng hợp
            File fullScript = new File("sql/ngo_full_schema_and_data.sql");
            if (!fullScript.exists()) {
                JOptionPane.showMessageDialog(
                    null,
                    "Không tìm thấy file sql/ngo_full_schema_and_data.sql!",
                    "Thiếu file SQL",
                    JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            executeSqlScript(st, fullScript);

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                null,
                "Lỗi khi tự động khởi tạo dữ liệu:\n" + e.getMessage(),
                "Lỗi khởi tạo Database",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Đọc và thực thi file SQL hỗ trợ đầy đủ cả DELIMITER $$ (Trigger/Procedure) và comment.
     */
    private static void executeSqlScript(Statement st, File sqlFile) throws Exception {
        String delimiter = ";";
        StringBuilder command = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(sqlFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();

                // Bỏ qua dòng trống hoặc comment SQL
                if (trimmed.isEmpty() || trimmed.startsWith("--") || trimmed.startsWith("#")) {
                    continue;
                }

                // Bắt lệnh đổi DELIMITER (ví dụ: DELIMITER $$ hoặc DELIMITER ;)
                if (trimmed.toUpperCase().startsWith("DELIMITER ")) {
                    delimiter = trimmed.substring("DELIMITER ".length()).trim();
                    continue;
                }

                // Bỏ qua lệnh SOURCE nếu chạy file 00_run_all
                if (trimmed.toUpperCase().startsWith("SOURCE ")) {
                    continue;
                }

                command.append(line).append("\n");

                if (trimmed.endsWith(delimiter)) {
                    String fullCmd = command.toString().trim();
                    String sql = fullCmd.substring(0, fullCmd.length() - delimiter.length()).trim();
                    if (!sql.isEmpty()) {
                        st.execute(sql);
                    }
                    command.setLength(0);
                }
            }

            // Thực thi câu lệnh cuối cùng nếu file không kết thúc bằng delimiter
            String remaining = command.toString().trim();
            if (!remaining.isEmpty()) {
                st.execute(remaining);
            }
        }
    }
}
