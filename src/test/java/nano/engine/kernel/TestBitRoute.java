package nano.engine.kernel;

import nano.engine.kernel.BitRoute;




public class TestBitRoute {

    private static int  readIntFromByteArray(byte[] tape, int offset){
	int result = 0;
	for (int i =1; i<= 4;i++){
	    int t=  (tape[i + offset -1] & 0xFF) << (32 -  8*i);
	    //System.out.printf("i = %d, result = %d\n",t,result);
	    result |= t;
	}
	return result;
    } 

    
    public static void main(String[] argv){
	//System.out.println("Testing BitRoute");
	var bitRouter = new BitRoute(true, null);
	bitRouter.encode("/user/{id}/help/me".getBytes());
	bitRouter.encode("/user/home/free/me".getBytes());
	bitRouter.encode("/user/{id}".getBytes());
	bitRouter.encode("/user/{id}/must/be".getBytes());
	bitRouter.encode("/user/constant/must/be".getBytes());
	var tape = bitRouter.getEncodeTape();
	//System.out.printf("%d\n", tape[2]);
	assert(tape[2]==4);
	//System.out.printf("%d\n", tape[5]);
	assert(tape[12]==-1);
	//System.out.printf(" record size = %d, %d\n", tape[1], tape[0]);
	assert(32 == (int)(tape[1]));
	assert(1618501362 ==readIntFromByteArray(tape, 13));
	assert(1747856039 ==readIntFromByteArray(tape, 28));
	//	assert(bitRouter.getNextFreeOffset() == 32);

	assert(32 == (int)(tape[33]));
	//	assert(bitRouter.getNextFreeOffset() == 64);

	assert(tape[66] == 2);
	//assert(bitRouter.getNextFreeOffset() == 86);

	var symbols = bitRouter.getSymbolsArrayList();
	//System.out.printf("%d\n", symbols.size());
	assert(symbols.size() == 5);

	assert(symbols.get(3).size() == 4);
	assert(symbols.get(3).get(0).size() == 4);
	assert(symbols.get(3).get(1).size() == 1);
	assert(symbols.get(3).get(3).size() == 2);

	var compiledSymbols = bitRouter.getCompiledSymbosl();
	var bitRouterDecoder = new BitRoute(false, compiledSymbols);


	bitRouterDecoder.decode("/user/1/help/me".getBytes(),tape);
	int[]indices =  bitRouterDecoder.getMatchedRecordIndices();
	assert(indices[0] > -1);
	for(int i=1;i< indices.length - 2;i++){
	    assert(indices[i]==-1);
	}
	assert(bitRouterDecoder.getMatches().length == 5);
	assert(bitRouterDecoder.getMatches()[0] == 0);
	assert(bitRouterDecoder.getMatches()[1] == -1);

	bitRouterDecoder.decode("/user/constant/must/be".getBytes(), tape);
	indices =  bitRouterDecoder.getMatchedRecordIndices();
	int failed = 0;
	for(int i :indices){
	    if(i == -1)
		failed++;
	}
	assert(failed==3);
	assert(indices[3]> -1);
	assert(indices[4]> -1);
	assert(bitRouterDecoder.getMatches().length == 5);
	long decider = BitRoute.getHandler(tape, indices);
	long bits = Long.bitCount(decider);
	System.out.println(bits);
	assert(bits==1);
	byte[] facts = new byte[64];
	long active = 7 + 16;
	facts[0] = (byte)128 + 4;
	facts[1] = (byte) 128 + 8;
	facts[2] = (byte) 32;
	facts[4] = (byte) 16;
	var winner = PostBitwiseMachine.decide(active, facts);
	System.out.println(winner);
	var n_facts = BitRoute.prepareFacts(tape);
	assert(n_facts[0]== (byte) 132);
	assert(n_facts[1]== (byte) 128);
	assert(n_facts[2]== (byte) 129);
	assert(n_facts[3]== (byte) 132);
	assert(n_facts[4]== (byte) 128);
	winner = PostBitwiseMachine.decide(decider, n_facts);
	System.out.println(winner);
    
	
    }
}
