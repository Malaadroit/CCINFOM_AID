package members;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Date;
import java.util.Scanner;

/**
 * Member 1 (Sevi) handles requesting units and their type-specific records:
 * units, barangays, evac_centers, and community_orgs.
 */
public class Member1 extends Member {

    private Connection conn;
    private static final Scanner SC = new Scanner(System.in);

    public Member1(Connection connection) {
        this.conn = connection;
    }

    /* Reads a non-empty line from the console - will change it if we go GUI*/
    private String readRequired(String prompt) {
        String value = "";
        while (value.trim().isEmpty()) {
            System.out.print(prompt);
            value = SC.nextLine().trim();
            if (value.isEmpty()) {
                System.out.println("This field cannot be empty. Please try again.");
            }
        }
        return value;
    }

    /* Verification: Reads an optional line. An empty value is allowed. */
    private String readOptional(String prompt) {
        System.out.print(prompt);
        return SC.nextLine().trim();
    }

    private int readPositiveInt(String prompt) {
        int value = 0;
        boolean valid = false;
        while (!valid) {
            System.out.print(prompt);
            String input = SC.nextLine().trim();
            try {
                value = Integer.parseInt(input);
                if (value > 0) {
                    valid = true;
                } else {
                    System.out.println("Please enter a number greater than zero.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
        return value;
    }

    private String readChoice(String prompt, String[] choices) {
        String value = "";
        boolean valid = false;
        while (!valid) {
            System.out.println(prompt);
            for (int i = 0; i < choices.length; i++) {
                System.out.println("[" + (i + 1) + "] " + choices[i]);
            }
            System.out.print("Enter choice: ");
            String input = SC.nextLine().trim();
            try {
                int choice = Integer.parseInt(input);
                if (choice >= 1 && choice <= choices.length) {
                    value = choices[choice - 1];
                    valid = true;
                } else {
                    System.out.println("Choice is outside the available range.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter an integer.");
            }
        }
        return value;
    }

    private boolean unitExists(Connection connection, String unitNo) throws SQLException {
        String sql = "SELECT unit_no FROM units WHERE unit_no = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void printUnitDetails(Connection connection, String unitNo, String unitType) throws SQLException {
        String sql;
        if ("Barangay".equals(unitType)) {
            sql = "SELECT brgyref, chair FROM barangays WHERE unit_no = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitNo);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        System.out.println("  Barangay reference: " + rs.getString("brgyref"));
                        System.out.println("  Barangay chair: " + rs.getString("chair"));
                    }
                }
            }
        } else if ("EvacuationCenter".equals(unitType)) {
            sql = "SELECT centerld, capacity, parent_no FROM evac_centers WHERE unit_no = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitNo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("  Center ID: " + rs.getString("centerld"));
                        System.out.println("  Capacity: " + rs.getInt("capacity"));
                        System.out.println("  Parent barangay reference: " + rs.getString("parent_no"));
                    }
                }
            }
        } else if ("CommunityOrg".equals(unitType)) {
            sql = "SELECT orgreg, repauth FROM community_orgs WHERE unit_no = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitNo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("  Organization registration: " + rs.getString("orgreg"));
                        System.out.println("  Representative authority: " + rs.getString("repauth"));
                    }
                }
            }
        }
    }

    private void printUnit(ResultSet rs, Connection connection) throws SQLException {
        String unitNo = rs.getString("unit_no");
        String unitType = rs.getString("unittype");
        System.out.println("\n----------------------------------------");
        System.out.println("Unit number: " + unitNo);
        System.out.println("Unit name: " + rs.getString("unitname"));
        System.out.println("Unit type: " + unitType);
        System.out.println("Address: " + rs.getString("address"));
        System.out.println("Barangay: " + rs.getString("brgyname") + " (" + rs.getString("brgycode") + ")");
        System.out.println("City: " + rs.getString("cityname") + " (" + rs.getString("citycode") + ")");
        System.out.println("Contact person: " + rs.getString("contact"));
        System.out.println("Phone: " + rs.getString("phone"));
        System.out.println("Registration date: " + rs.getDate("regdate"));
        System.out.println("Status: " + rs.getString("unitstat"));
        printUnitDetails(connection, unitNo, unitType);
    }

    @Override
    public void CreateRecord(Connection connection, int chosenTable) {
        // CRUD Section passes table number 2 for Member 1.
        if (chosenTable != 2) {
            System.out.println("Error: Wrong Create Record Table Selection");
            return;
        }

        boolean oldAutoCommit = true;
        try {
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            System.out.println("\n=== CREATE REQUESTING UNIT ===");
            String unitNo = readRequired("Unit number: ");
            String unitName = readRequired("Unit name: ");
            String unitType = readChoice("Select unit type:", new String[] {"Barangay", "EvacuationCenter", "CommunityOrg"});
            String address = readRequired("Street address: ");
            String brgyCode = readRequired("Barangay code: ");
            String brgyName = readRequired("Barangay name: ");
            String cityCode = readRequired("City code: ");
            String cityName = readRequired("City name: ");
            String contact = readRequired("Contact person: ");
            String phone = readOptional("Phone number (leave blank if none): ");
            String regDateText = readRequired("Registration date (YYYY-MM-DD): ");
            Date regDate = Date.valueOf(regDateText);
            String unitStatus = readChoice("Select unit status:", new String[] {"Active", "OnHold", "Inactive"});

            String sql = "INSERT INTO units (unit_no, unitname, unittype, address, brgycode, brgyname, citycode, cityname, contact, phone, regdate, unitstat) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitNo);
                ps.setString(2, unitName);
                ps.setString(3, unitType);
                ps.setString(4, address);
                ps.setString(5, brgyCode);
                ps.setString(6, brgyName);
                ps.setString(7, cityCode);
                ps.setString(8, cityName);
                ps.setString(9, contact);
                if (phone.isEmpty()) {
                    ps.setNull(10, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(10, phone);
                }
                ps.setDate(11, regDate);
                ps.setString(12, unitStatus);
                ps.executeUpdate();
            }

            // Insert the matching child-table record based on the selected unit type.
            if ("Barangay".equals(unitType)) {
                String brgyRef = readRequired("Barangay reference: ");
                String chair = readRequired("Barangay chair: ");
                String childSql = "INSERT INTO barangays (unit_no, brgyref, chair) VALUES (?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(childSql)) {
                    ps.setString(1, unitNo);
                    ps.setString(2, brgyRef);
                    ps.setString(3, chair);
                    ps.executeUpdate();
                }
            } else if ("EvacuationCenter".equals(unitType)) {
                String centerId = readRequired("Evacuation center ID: ");
                int capacity = readPositiveInt("Maximum capacity: ");
                String parentNo = readRequired("Parent barangay reference (brgyref): ");
                String childSql = "INSERT INTO evac_centers (unit_no, centerld, capacity, parent_no) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(childSql)) {
                    ps.setString(1, unitNo);
                    ps.setString(2, centerId);
                    ps.setInt(3, capacity);
                    ps.setString(4, parentNo);
                    ps.executeUpdate();
                }
            } else {
                String orgReg = readRequired("Organization registration: ");
                String repAuth = readRequired("Representative authority: ");
                String childSql = "INSERT INTO community_orgs (unit_no, orgreg, repauth) VALUES (?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(childSql)) {
                    ps.setString(1, unitNo);
                    ps.setString(2, orgReg);
                    ps.setString(3, repAuth);
                    ps.executeUpdate();
                }
            }

            connection.commit();
            System.out.println("Requesting unit created successfully!");
        } catch (IllegalArgumentException e) {
            rollbackQuietly(connection);
            System.out.println("Invalid date. Please use YYYY-MM-DD (example: 2026-12-01).");
        } catch (SQLException e) {
            rollbackQuietly(connection);
            System.out.println("Could not create requesting unit: " + e.getMessage());
        } finally {
            restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public void ReadRecord(Connection connection, int chosenTable) {
        if (chosenTable != 2) {
            System.out.println("Error: Wrong Read Record Table Selection");
            return;
        }

        String sql = "SELECT * FROM units ORDER BY unit_no";
        int count = 0;
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            System.out.println("\n=== ALL REQUESTING UNITS ===");
            while (rs.next()) {
                printUnit(rs, connection);
                count++;
            }
            if (count == 0) {
                System.out.println("No requesting units found.");
            } else {
                System.out.println("\nTotal units: " + count);
            }
        } catch (SQLException e) {
            System.out.println("Could not retrieve requesting units: " + e.getMessage());
        }
    }

    @Override
    public void SearchRecord(Connection connection, int chosenTable) {
        if (chosenTable != 2) {
            System.out.println("Error: Wrong Search Record Table Selection");
            return;
        }

        System.out.println("\n=== SEARCH REQUESTING UNITS ===");
        String keyword = readRequired("Enter unit number, unit name, barangay, city, type, or status: ");
        String sql = "SELECT * FROM units WHERE unit_no LIKE ? OR unitname LIKE ? OR brgyname LIKE ? "
                + "OR cityname LIKE ? OR unittype LIKE ? OR unitstat LIKE ? ORDER BY unit_no";
        int count = 0;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            String pattern = "%" + keyword + "%";
            for (int i = 1; i <= 6; i++) {
                ps.setString(i, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    printUnit(rs, connection);
                    count++;
                }
            }
            if (count == 0) {
                System.out.println("No matching requesting unit was found.");
            } else {
                System.out.println("\nMatching units: " + count);
            }
        } catch (SQLException e) {
            System.out.println("Could not search requesting units: " + e.getMessage());
        }
    }

    @Override
    public void UpdateRecord(Connection connection, int chosenTable) {
        if (chosenTable != 2) {
            System.out.println("Error: Wrong Update Record Table Selection");
            return;
        }

        System.out.println("\n=== UPDATE REQUESTING UNIT ===");
        String unitNo = readRequired("Enter unit number to update: ");
        boolean oldAutoCommit = true;
        try {
            oldAutoCommit = connection.getAutoCommit();
            if (!unitExists(connection, unitNo)) {
                System.out.println("Unit number does not exist.");
                return;
            }

            connection.setAutoCommit(false);

            String unitName = readRequired("New unit name: ");
            String address = readRequired("New street address: ");
            String brgyCode = readRequired("New barangay code: ");
            String brgyName = readRequired("New barangay name: ");
            String cityCode = readRequired("New city code: ");
            String cityName = readRequired("New city name: ");
            String contact = readRequired("New contact person: ");
            String phone = readOptional("New phone number (blank for none): ");
            String regDateText = readRequired("New registration date (YYYY-MM-DD): ");
            Date regDate = Date.valueOf(regDateText);
            String unitStatus = readChoice("New unit status:", new String[] {"Active", "OnHold", "Inactive"});

            String sql = "UPDATE units SET unitname = ?, address = ?, brgycode = ?, brgyname = ?, citycode = ?, cityname = ?, contact = ?, phone = ?, regdate = ?, unitstat = ? WHERE unit_no = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitName);
                ps.setString(2, address);
                ps.setString(3, brgyCode);
                ps.setString(4, brgyName);
                ps.setString(5, cityCode);
                ps.setString(6, cityName);
                ps.setString(7, contact);
                if (phone.isEmpty()) {
                    ps.setNull(8, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(8, phone);
                }
                ps.setDate(9, regDate);
                ps.setString(10, unitStatus);
                ps.setString(11, unitNo);
                ps.executeUpdate();
            }

            // Update the subtype-specific columns without changing the unit's type.
            String typeSql = "SELECT unittype FROM units WHERE unit_no = ?";
            String unitType;
            try (PreparedStatement ps = connection.prepareStatement(typeSql)) {
                ps.setString(1, unitNo);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    unitType = rs.getString("unittype");
                }
            }

            if ("Barangay".equals(unitType)) {
                String brgyRef = readRequired("New barangay reference: ");
                String chair = readRequired("New barangay chair: ");
                String sqlChild = "UPDATE barangays SET brgyref = ?, chair = ? WHERE unit_no = ?";
                try (PreparedStatement ps = connection.prepareStatement(sqlChild)) {
                    ps.setString(1, brgyRef);
                    ps.setString(2, chair);
                    ps.setString(3, unitNo);
                    ps.executeUpdate();
                }
            } else if ("EvacuationCenter".equals(unitType)) {
                String centerId = readRequired("New evacuation center ID: ");
                int capacity = readPositiveInt("New maximum capacity: ");
                String parentNo = readRequired("New parent barangay reference (brgyref): ");
                String sqlChild = "UPDATE evac_centers SET centerld = ?, capacity = ?, parent_no = ? WHERE unit_no = ?";
                try (PreparedStatement ps = connection.prepareStatement(sqlChild)) {
                    ps.setString(1, centerId);
                    ps.setInt(2, capacity);
                    ps.setString(3, parentNo);
                    ps.setString(4, unitNo);
                    ps.executeUpdate();
                }
            } else {
                String orgReg = readRequired("New organization registration: ");
                String repAuth = readRequired("New representative authority: ");
                String sqlChild = "UPDATE community_orgs SET orgreg = ?, repauth = ? WHERE unit_no = ?";
                try (PreparedStatement ps = connection.prepareStatement(sqlChild)) {
                    ps.setString(1, orgReg);
                    ps.setString(2, repAuth);
                    ps.setString(3, unitNo);
                    ps.executeUpdate();
                }
            }

            connection.commit();
            System.out.println("Requesting unit updated successfully!");
        } catch (IllegalArgumentException e) {
            rollbackQuietly(connection);
            System.out.println("Invalid date. Please use YYYY-MM-DD (example: 2026-12-01).");
        } catch (SQLException e) {
            rollbackQuietly(connection);
            System.out.println("Could not update requesting unit: " + e.getMessage());
        } finally {
            restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public void DeleteRecord(Connection connection, int chosenTable) {
        if (chosenTable != 2) {
            System.out.println("Error: Wrong Delete Record Table Selection");
            return;
        }

        System.out.println("\n=== DELETE REQUESTING UNIT ===");
        String unitNo = readRequired("Enter unit number to delete: ");
        boolean oldAutoCommit = true;
        try {
            if (!unitExists(connection, unitNo)) {
                System.out.println("Unit number does not exist.");
                return;
            }

            String confirm = readChoice("Are you sure you want to delete " + unitNo + "?", new String[] {"Yes", "No"});
            if ("No".equals(confirm)) {
                System.out.println("Deletion cancelled.");
                return;
            }

            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            // Delete the matching subtype row first because it references units.
            String[] childTables = {"barangays", "evac_centers", "community_orgs"};
            for (int i = 0; i < childTables.length; i++) {
                String sql = "DELETE FROM " + childTables[i] + " WHERE unit_no = ?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, unitNo);
                    ps.executeUpdate();
                }
            }

            // The database may reject this if requests or another evac center still references the unit.
            String sql = "DELETE FROM units WHERE unit_no = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, unitNo);
                ps.executeUpdate();
            }

            connection.commit();
            System.out.println("Requesting unit deleted successfully!");
        } catch (SQLException e) {
            rollbackQuietly(connection);
            System.out.println("Could not delete requesting unit. It may be referenced by existing requests or evacuation centers.");
            System.out.println("Database message: " + e.getMessage());
        } finally {
            restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public void MySQLReport(Connection connection) {
        // Requesting-Unit Activity: one row per unit, with its request activity summarized.
        String sql = "SELECT u.unit_no, u.unitname, u.unittype, u.brgyname, u.cityname, u.unitstat, "
                + "COUNT(r.req_no) AS total_requests, "
                + "SUM(CASE WHEN r.reqstat = 'Submitted' THEN 1 ELSE 0 END) AS submitted_requests, "
                + "SUM(CASE WHEN r.reqstat = 'UnderReview' THEN 1 ELSE 0 END) AS under_review_requests, "
                + "SUM(CASE WHEN r.reqstat = 'Approved' THEN 1 ELSE 0 END) AS approved_requests, "
                + "SUM(CASE WHEN r.reqstat = 'Rejected' THEN 1 ELSE 0 END) AS rejected_requests, "
                + "SUM(CASE WHEN r.reqstat = 'Cancelled' THEN 1 ELSE 0 END) AS cancelled_requests "
                + "FROM units u LEFT JOIN requests r ON u.unit_no = r.unit_no "
                + "GROUP BY u.unit_no, u.unitname, u.unittype, u.brgyname, u.cityname, u.unitstat "
                + "ORDER BY total_requests DESC, u.unit_no";

        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            System.out.println("\n================ REQUESTING-UNIT ACTIVITY REPORT ================");
            System.out.printf("%-14s %-24s %-18s %-18s %-10s %6s %6s %6s %6s %6s %6s%n",
                    "UNIT NO.", "UNIT NAME", "TYPE", "BARANGAY", "STATUS", "TOTAL", "SUB", "REVIEW", "APP", "REJ", "CANC");
            System.out.println("-------------------------------------------------------------------------------------------------------------------------------");
            int count = 0;
            while (rs.next()) {
                System.out.printf("%-14s %-24.24s %-18s %-18.18s %-10s %6d %6d %6d %6d %6d %6d%n",
                        rs.getString("unit_no"), rs.getString("unitname"), rs.getString("unittype"),
                        rs.getString("brgyname"), rs.getString("unitstat"),
                        rs.getInt("total_requests"), rs.getInt("submitted_requests"),
                        rs.getInt("under_review_requests"), rs.getInt("approved_requests"),
                        rs.getInt("rejected_requests"), rs.getInt("cancelled_requests"));
                count++;
            }
            System.out.println("-------------------------------------------------------------------------------------------------------------------------------");
            System.out.println("Total requesting units: " + count);
            System.out.println("SUB = Submitted | REVIEW = Under Review | APP = Approved | REJ = Rejected | CANC = Cancelled");
        } catch (SQLException e) {
            System.out.println("Could not generate Requesting-Unit Activity report: " + e.getMessage());
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            System.out.println("Could not roll back transaction: " + e.getMessage());
        }
    }

    private void restoreAutoCommit(Connection connection, boolean oldAutoCommit) {
        try {
            connection.setAutoCommit(oldAutoCommit);
        } catch (SQLException e) {
            System.out.println("Could not restore connection settings: " + e.getMessage());
        }
    }
}
