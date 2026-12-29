package net.neoforged.fml;

/** A line a mod puts at the head of crash reports. */
public interface ICrashReportHeader {
    String getHeader();
}
