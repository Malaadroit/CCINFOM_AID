package enumerations;

public enum MEMBERSINDEX {
	
	MEMBER1(0),
	MEMBER2(1),
	MEMBER3(2),
	MEMBER4(3);
	
	private final int val;
	
	private MEMBERSINDEX(int val)
	{
		this.val = val;
	}
	
	public int getVal()
	{
		return this.val;
	}
}
