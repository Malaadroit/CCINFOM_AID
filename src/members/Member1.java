package members;

import java.sql.Connection;

import main.*;
public class Member1 extends Member{

	
	private Connection conn;
	
	
	public Member1(Connection connection)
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
