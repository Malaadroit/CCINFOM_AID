package members;

import java.sql.Connection;

import main.*;
public class Member2 extends Member{
	
	private Connection conn;
	
	
	public Member2(Connection connection)
	{
		this.conn = connection;
	}
	
	@Override
	public void CreateRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void ReadRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void UpdateRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void DeleteRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void MySQLReport(Connection conn) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void SearchRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}
	
}
