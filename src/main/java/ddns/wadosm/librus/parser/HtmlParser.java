package ddns.wadosm.librus.parser;

public interface HtmlParser<T> {

    T parse(String html);
}
