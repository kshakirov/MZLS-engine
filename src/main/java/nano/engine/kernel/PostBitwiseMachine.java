package nano.engine.kernel;

public class PostBitwiseMachine {

    public static long decide(long indices, byte[] facts){
	var a = 0L;
	var mask = 0L;

	for (int i=0;i< 64;i++){
	    var valid = (((facts[i] & 0x80))) == 0x80 ? 1L : 0L ;
	    mask |= valid << i;
	}
	System.out.printf("mask valid = %d, indices  = %d \n",mask, indices);
	a |= indices & mask;
	byte bMask = 32;
	for (int m=0;m < 6;m++){
	    var bIMask = bMask >> m;
	    long b =0;
	    for (int i=0;i < 64;i++){
		long bI = (facts[i] & bIMask) == bIMask ? 1L :0L ;
		b |= bI << i; 
	    }
	    b = b & a;
	    if((a ^ b) != 0){
		a = a ^ b;
	    }
	}
	
	return a;
    }
}
