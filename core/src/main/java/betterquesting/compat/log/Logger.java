package betterquesting.compat.log;

/** The log4j calls the data layer makes. The sink can be replaced, by default it prints to standard error. */
public class Logger
{
    public interface Sink
    {
        void log(Level level, String message, Throwable error);
    }

    private volatile Sink sink = (level, message, error) -> {
        System.err.println("[BetterQuesting/" + level + "] " + message);
        if(error != null) error.printStackTrace();
    };

    public Sink setSink(Sink newSink)
    {
        Sink old = sink;
        sink = newSink;
        return old;
    }

    public void log(Level level, String message) { sink.log(level, message, null); }
    public void log(Level level, String message, Throwable error) { sink.log(level, message, error); }
    public void info(String message) { log(Level.INFO, message); }
    public void warn(String message) { log(Level.WARN, message); }
    public void error(String message) { log(Level.ERROR, message); }
    public void error(String message, Throwable error) { log(Level.ERROR, message, error); }
}
