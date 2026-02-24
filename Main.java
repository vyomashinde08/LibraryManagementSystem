import java.sql.*;
import java.util.*;

public class Main {

    // =============== DATABASE CONNECTION (JAR FRIENDLY) ================= //
    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // IMPORTANT for .jar linking
            return DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/librarydb",
                    "root",
                    "Vyovan@280808"   // your MySQL password
            );
        } catch (Exception e) {
            System.out.println("DB Connection Error: " + e);
            return null;
        }
    }

    // ================== 1. ADD BOOK ================== //
    public static void addBook(String title, String author, int qty) {
        try (Connection con = getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO books(title, author, quantity, available) VALUES (?,?,?,?)"
            );
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, qty);
            ps.setInt(4, qty);
            ps.executeUpdate();

            System.out.println("✔ Book Added Successfully!");
        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 2. VIEW BOOKS ================== //
    public static void viewBooks() {
        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM books")) {

            System.out.println("\nID  Title            Author          Qty  Avl");
            while (rs.next()) {
                System.out.printf(
                        "%d  %-15s %-15s %3d %3d\n",
                        rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getInt(5)
                );
            }
        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 3. SEARCH BOOK ================== //
    public static void searchBook(String key) {
        try (Connection con = getConnection()) {

            PreparedStatement ps = con.prepareStatement(
                    "SELECT * FROM books WHERE title LIKE ? OR author LIKE ?"
            );
            ps.setString(1, "%" + key + "%");
            ps.setString(2, "%" + key + "%");

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                System.out.println(
                        rs.getInt("id") + " | " +
                        rs.getString("title") + " | " +
                        rs.getString("author")
                );
            }

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 4. UPDATE QUANTITY ================== //
    public static void updateQuantity(int id, int qty) {
        try (Connection con = getConnection()) {

            PreparedStatement ps = con.prepareStatement(
                    "UPDATE books SET quantity=?, available=? WHERE id=?"
            );
            ps.setInt(1, qty);
            ps.setInt(2, qty);
            ps.setInt(3, id);

            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "✔ Updated!" : "✖ Book not found");

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 5. DELETE BOOK ================== //
    public static void deleteBook(int id) {
        try (Connection con = getConnection()) {
            PreparedStatement ps = con.prepareStatement("DELETE FROM books WHERE id=?");
            ps.setInt(1, id);

            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "✔ Deleted" : "✖ Book Not Found");

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 6. ADD MEMBER ================== //
    public static void addMember(String name, String phone) {
        try (Connection con = getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO members(name, phone) VALUES (?,?)"
            );
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.executeUpdate();

            System.out.println("✔ Member Added");

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 7. VIEW MEMBERS ================== //
    public static void viewMembers() {
        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM members")) {

            System.out.println("\nID   Name         Phone");
            while (rs.next()) {
                System.out.printf("%d   %-12s %s\n",
                        rs.getInt(1), rs.getString(2), rs.getString(3)
                );
            }

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 8. ISSUE BOOK ================== //
    public static void issueBook(int bookId, int memberId) {
        try (Connection con = getConnection()) {

            PreparedStatement chk = con.prepareStatement("SELECT available FROM books WHERE id=?");
            chk.setInt(1, bookId);

            ResultSet rs = chk.executeQuery();
            if (!rs.next() || rs.getInt(1) <= 0) {
                System.out.println("✖ Book Not Available!");
                return;
            }

            PreparedStatement reduce = con.prepareStatement(
                    "UPDATE books SET available = available - 1 WHERE id=?"
            );
            reduce.setInt(1, bookId);
            reduce.executeUpdate();

            PreparedStatement ins = con.prepareStatement(
                    "INSERT INTO transactions(book_id, member_id, issue_date) VALUES (?,?,CURDATE())"
            );
            ins.setInt(1, bookId);
            ins.setInt(2, memberId);
            ins.executeUpdate();

            System.out.println("✔ Book Issued!");

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 9. RETURN BOOK ================== //
    public static void returnBook(int transId) {
        try (Connection con = getConnection()) {

            PreparedStatement ps = con.prepareStatement(
                    "SELECT book_id FROM transactions WHERE id=? AND return_date IS NULL"
            );
            ps.setInt(1, transId);
            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                System.out.println("✖ Invalid Transaction!");
                return;
            }

            int bookId = rs.getInt(1);

            PreparedStatement inc = con.prepareStatement(
                    "UPDATE books SET available = available + 1 WHERE id=?"
            );
            inc.setInt(1, bookId);
            inc.executeUpdate();

            PreparedStatement upd = con.prepareStatement(
                    "UPDATE transactions SET return_date = CURDATE() WHERE id=?"
            );
            upd.setInt(1, transId);
            upd.executeUpdate();

            System.out.println("✔ Book Returned!");

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 10. VIEW ISSUED BOOKS ================== //
    public static void viewIssuedBooks() {
        try (Connection con = getConnection()) {

            String query = """
                    SELECT t.id, b.title, m.name, t.issue_date
                    FROM transactions t
                    JOIN books b ON t.book_id = b.id
                    JOIN members m ON t.member_id = m.id
                    WHERE t.return_date IS NULL
                    """;

            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(query);

            System.out.println("\nTxn | Book | Member | Issue Date");
            while (rs.next()) {
                System.out.println(
                        rs.getInt(1) + " | " +
                        rs.getString(2) + " | " +
                        rs.getString(3) + " | " +
                        rs.getDate(4)
                );
            }

        } catch (Exception e) {
            System.out.println(e);
        }
    }

    // ================== 11. MENU ================== //
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {

            System.out.println("\n===== LIBRARY MENU =====");
            System.out.println("1. Add Book");
            System.out.println("2. View Books");
            System.out.println("3. Search Book");
            System.out.println("4. Update Book Quantity");
            System.out.println("5. Delete Book");
            System.out.println("6. Add Member");
            System.out.println("7. View Members");
            System.out.println("8. Issue Book");
            System.out.println("9. Return Book");
            System.out.println("10. View Issued Books");
            System.out.println("11. Exit");
            System.out.print("Enter choice: ");

            int c = sc.nextInt();

            switch (c) {
                case 1 -> {
                    sc.nextLine();
                    System.out.print("Title: ");
                    String t = sc.nextLine();
                    System.out.print("Author: ");
                    String a = sc.nextLine();
                    System.out.print("Quantity: ");
                    int q = sc.nextInt();
                    addBook(t, a, q);
                }
                case 2 -> viewBooks();
                case 3 -> {
                    sc.nextLine();
                    System.out.print("Keyword: ");
                    searchBook(sc.nextLine());
                }
                case 4 -> {
                    System.out.print("Book ID: ");
                    int id = sc.nextInt();
                    System.out.print("New Quantity: ");
                    int q = sc.nextInt();
                    updateQuantity(id, q);
                }
                case 5 -> {
                    System.out.print("Book ID: ");
                    deleteBook(sc.nextInt());
                }
                case 6 -> {
                    sc.nextLine();
                    System.out.print("Name: ");
                    String n = sc.nextLine();
                    System.out.print("Phone: ");
                    String p = sc.nextLine();
                    addMember(n, p);
                }
                case 7 -> viewMembers();
                case 8 -> {
                    System.out.print("Book ID: ");
                    int b = sc.nextInt();
                    System.out.print("Member ID: ");
                    int m = sc.nextInt();
                    issueBook(b, m);
                }
                case 9 -> {
                    System.out.print("Transaction ID: ");
                    returnBook(sc.nextInt());
                }
                case 10 -> viewIssuedBooks();
                case 11 -> {
                    System.out.println("Exiting...");
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }
}
