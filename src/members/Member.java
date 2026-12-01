package members;

import java.sql.Connection;

public abstract class Member  {
	public abstract void CreateRecord(Connection conn, int chosenTable);
	public abstract void ReadRecord(Connection conn, int chosenTable);
	public abstract void SearchRecord(Connection conn, int chosenTable);
	public abstract void UpdateRecord(Connection conn, int chosenTable);
	public abstract void DeleteRecord(Connection conn, int chosenTable);
	public abstract void MySQLReport(Connection conn);
}
