package enumerations;


public enum MODES {
	CREATE(1),
	READ(2),
	SEARCH(3),
	UPDATE(4),
	DELETE(5),
	REPORT(6);
	private final int val;
	
	private MODES (int val)
	{
		this.val = val;
	}
	
	public int getVal()
	{
		return this.val;
	}
	
	public static final int getVal(MODES mode)
	{
		return mode.getVal();
	}
}
