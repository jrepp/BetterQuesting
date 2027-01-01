package betterquesting.api.utils;

import java.io.File;

/** A saved file exists and can not be understood. Loading stops, and nothing is written over it. */
public class UnreadableFileException extends IllegalStateException
{
    public UnreadableFileException(File file, String reason, Throwable cause)
    {
        super("Can not load " + file.getAbsolutePath() + ": " + reason + ". Repair or remove the file.", cause);
    }
}
