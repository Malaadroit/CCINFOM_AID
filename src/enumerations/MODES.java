package enumerations;


public enum MODES {
	CREATE(1),
	READ(2),
	UPDATE(3),
	DELETE(4),
	REPORT(5);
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
