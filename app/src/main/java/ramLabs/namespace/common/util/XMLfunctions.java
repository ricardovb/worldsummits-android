package ramLabs.namespace.common.util;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.StringReader;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

//import worldsummits.ramLabs.namespace.Consts;
//import android.util.Log;

public class XMLfunctions {

    public static Document XMLfromString(String xml) {

        Document doc;

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        try {

            DocumentBuilder db = dbf.newDocumentBuilder();

            InputSource is = new InputSource();
            is.setCharacterStream(new StringReader(xml));
            doc = db.parse(is);

        } catch (ParserConfigurationException e) {
//			Log.e(Consts.LOG_TAG, "XML parse error: ", e);
            return null;
        } catch (SAXException e) {
//			Log.e(Consts.LOG_TAG, "Wrong XML file structure: ", e);
            return null;
        } catch (IOException e) {
//			Log.e(Consts.LOG_TAG, "XML I/O exeption: ", e);
            return null;
        }

        return doc;

    }

    /**
     * Returns element value
     *
     * @param elem element (it is XML tag)
     * @return Element value otherwise empty String
     */
    private static String getElementValue(Node elem) {
        Node kid;
        if (elem != null) {
            if (elem.hasChildNodes()) {
                for (kid = elem.getFirstChild(); kid != null; kid = kid.getNextSibling()) {
                    if (kid.getNodeType() == Node.TEXT_NODE) {
                        return kid.getNodeValue();
                    }
                }
            }
        }
        return "";
    }

    public static String getValue(Element item, String str) {
        NodeList n = item.getElementsByTagName(str);
        return XMLfunctions.getElementValue(n.item(0));
    }
}
