package com.recoia.bookservice.dto;

import java.util.ArrayList;
import java.util.List;

public class ImportReport {
    private int totalRows;
    private int imported;
    private int rejected;
    private List<String> errors = new ArrayList<>();
    public int getTotalRows() { return totalRows; }
    public void setTotalRows(int totalRows) { this.totalRows = totalRows; }
    public int getImported() { return imported; }
    public void setImported(int imported) { this.imported = imported; }
    public int getRejected() { return rejected; }
    public void setRejected(int rejected) { this.rejected = rejected; }
    public List<String> getErrors() { return errors; }
    public void addError(String error) { this.errors.add(error); }
}
