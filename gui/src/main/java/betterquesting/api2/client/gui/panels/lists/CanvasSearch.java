package betterquesting.api2.client.gui.panels.lists;

import betterquesting.api2.client.gui.misc.IGuiRect;

import java.util.*;
import java.util.concurrent.TimeUnit;

public abstract class CanvasSearch<T, E> extends CanvasScrolling
{
    private String searchTerm = "";
    private Iterator<E> searching = null;
    private long searchStart;
    private int resultWidth = 256; // Used for organising ongoing search results even if the size changes midway
    private int searchIdx = 0; // Where are we in the ongoing search?
    private final ArrayDeque<T> pendingResults = new ArrayDeque<>();
    private final List<T> savedResults = new ArrayList<>();
    
    public CanvasSearch(IGuiRect rect)
    {
        super(rect);
    }
    
    public void setSearchFilter(String text)
    {
        this.searchTerm = text.toLowerCase();
        refreshSearch();
    }
    
    @Override
    public void initPanel()
    {
        super.initPanel();
        refreshSearch();
    }
    
    @Override
    public void drawPanel(int mx, int my, float partialTick)
    {
        updateSearch();
        updateResults();
        
        super.drawPanel(mx, my, partialTick);
    }
    
    public void refreshSearch()
    {
        this.resetCanvas();
        this.searchIdx = 0;
        this.searching = getIterator();
        this.resultWidth = this.getTransform().getWidth();
        this.pendingResults.clear();
        this.savedResults.clear();
    }
    
    private void updateSearch()
    {
        if(searching == null)
        {
            return;
        } else if(!searching.hasNext())
        {
            searching = null;
            return;
        }
    
        searchStart = System.nanoTime();
        
        ArrayDeque<T> tmp = new ArrayDeque<>();
        while(searching.hasNext() && TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - searchStart) < 10)
        {
            E entry = searching.next();
            
            if(entry != null)
            {
                queryMatches(entry, searchTerm, tmp);
            }
        }
        
        pendingResults.addAll(tmp);
        savedResults.addAll(tmp);
        
    }
    
    private void updateResults()
    {
        if(pendingResults.isEmpty())
        {
            return;
        }
        
        searchStart = System.nanoTime();
        
        while(!pendingResults.isEmpty() && TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - searchStart) < 100)
        {
            if(addResult(pendingResults.poll(), searchIdx, resultWidth)) searchIdx++;
        }
        
    }
    
    public List<T> getResults()
    {
        return Collections.unmodifiableList(savedResults);
    }
    
    protected abstract Iterator<E> getIterator();
    protected abstract void queryMatches(E value, String query, final ArrayDeque<T> results);
    protected abstract boolean addResult(T entry, int index, int cachedWidth);
}
