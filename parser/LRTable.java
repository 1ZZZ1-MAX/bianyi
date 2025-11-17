package parser;
import java.util.*;

import grammar.SymbolType;

public class LRTable {
	private HashMap<Integer, HashMap<SymbolType, LRTableEntry>> table = null;
	
	public LRTable() {
		this.table = new HashMap<Integer, HashMap<SymbolType, LRTableEntry>>();
	}
	
	/*automatic construct LRTable for CFGBlock Here*/
	public void init() {
		
	}


	public void addItem(int row, SymbolType column, LRTableEntry entry) {
		HashMap<SymbolType, LRTableEntry> tmp = null;
		tmp = table.get(row);
		if(tmp == null) tmp = new HashMap<SymbolType, LRTableEntry>();
		tmp.put(column, entry);
		table.put(row, tmp);
	}
	
	public LRTableEntry get(int row, SymbolType column) {
		HashMap<SymbolType, LRTableEntry> tmp = null;
		tmp = table.get(row);
		if(tmp == null) return null;
		return tmp.get(column);
	}
	
	public String toString() {
		if(table == null) return null;
		StringBuffer buf = new StringBuffer();
		for(int row : table.keySet()) {
			HashMap<SymbolType, LRTableEntry> columns = table.get(row);
			for(SymbolType symbol : columns.keySet()) {
				buf.append("[" + row + "," + symbol +"]=" + columns.get(symbol));
				buf.append("\n");
			}
		}
		return buf.toString();
	}
}
