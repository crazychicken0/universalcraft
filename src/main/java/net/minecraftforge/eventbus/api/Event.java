package net.minecraftforge.eventbus.api;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public class Event {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface HasResult {
    }

    public enum Result {
        DENY,
        DEFAULT,
        ALLOW
    }

    private boolean canceled;
    private Result result = Result.DEFAULT;
    private EventPriority phase;

    public Event() {
    }

    /** Forge generates overrides of this and {@link #hasResult} from the annotations; looking them up has the same effect. */
    public boolean isCancelable() {
        return marked(Cancelable.class);
    }

    public boolean hasResult() {
        return marked(HasResult.class);
    }

    private boolean marked(Class<? extends Annotation> annotation) {
        for (Class<?> c = getClass(); c != Event.class; c = c.getSuperclass()) {
            if (c.isAnnotationPresent(annotation)) return true;
        }
        return false;
    }

    public boolean isCanceled() {
        return canceled;
    }

    public void setCanceled(boolean cancel) {
        if (!isCancelable()) {
            throw new UnsupportedOperationException("Attempted to cancel a non-cancelable event: " + getClass().getName());
        }
        canceled = cancel;
    }

    public void cancel() {
        setCanceled(true);
    }

    public Result getResult() {
        return result;
    }

    public void setResult(Result value) {
        result = value;
    }

    public EventPriority getPhase() {
        return phase;
    }

    public void setPhase(EventPriority value) {
        phase = value;
    }
}
