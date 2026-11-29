package ramLabs.namespace.common.engines;

import android.os.AsyncTask;
import android.os.Handler;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.protocol.BasicHttpContext;
import org.apache.http.protocol.HTTP;
import org.apache.http.protocol.HttpContext;
import org.apache.http.util.EntityUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;

import ramLabs.namespace.common.entities.fmm.FmmNew;
import ramLabs.namespace.common.entities.fmm.FmmNewsTaskResult;
import ramLabs.namespace.common.util.XMLfunctions;

public class GetFmmNewsTask extends AsyncTask<Void, Void, FmmNewsTaskResult> {

    private final Handler _mHandler;
    public static FmmNewsTaskResult LastResult = null;

    public static String ParteDeAccidente = "";
    public static String Formacion = "";
    public static String Altitud = "";
    public static String Facebook = "";
    public static String Twitter = "";

    private static final String FmmUrl = "http://www.fmm.es";

    public GetFmmNewsTask(Handler mHandler) {
        super();
        _mHandler = mHandler;
    }

    @Override
    protected FmmNewsTaskResult doInBackground(Void... params) {
        try {
            Thread.currentThread().setName("GetFmmNewsTask");

            try {

//						Log.i(Consts.LOG_TAG, "GetFmmNewsTask.doInBackground... ");

                final String xml = getStatusFromWeb();

                if (!xml.equals("")) {
                    try {
//								Log.i(Consts.LOG_TAG, "GetStatusTask, xml: " + xml);

                        //Gets new urls
                        FmmNewsTaskResult result = new FmmNewsTaskResult();

                        Document doc = XMLfunctions.XMLfromString(xml.replace("\t", " ").replace("\n", " ").replace("\r", " ")
                                .replace("class=\"ja-headlines-suggest_dialog jahl-horizontal\"", "")
                                .replace("style=\"visibility:visible\"", "")
                                .replace("style=\"visibility:hidden\"", "")
                                .replace("style=\"white-space:nowrap; \"", "")
                                .replace("id=\"jahl-wapper-items-jalh-modid196\"", "id=##jahl-wapper-items-jalh-modid196##")
                                .replace("<!-- HEADLINE CONTENT -->", "")
                                .replace("<!-- //HEADLINE CONTENT -->", "")
                                .replace("title=\"", "title=##")
                                .replace("\">", "##>")
                                .replace("\"  href=\"", "##  href=##")
                                .replace("\"", "")
                                .replace("##", "\""));

                        if (doc != null) {
                            Element newsNode = doc.getElementById("jahl-wapper-items-jalh-modid196");

                            NodeList nodeList = newsNode.getChildNodes();
                            for (int i = 0; i < nodeList.getLength(); i++) {
                                Node node = nodeList.item(i);

                                String textCont = node.getTextContent();

                                if (!textCont.equals("")) {
                                    try {
                                        FmmNew fmmNew = new FmmNew();
                                        fmmNew.Id = result.News.size();
                                        fmmNew.Text = textCont.trim();
                                        fmmNew.Description = node.getChildNodes().item(1).getAttributes().getNamedItem("title").getTextContent().replace("\n", "").trim();
                                        fmmNew.Link = FmmUrl + node.getChildNodes().item(1).getAttributes().getNamedItem("href").getTextContent().replace("\n", "");

//											Log.e(Consts.LOG_TAG, "News Id: " + fmmNew.Id + "\n" 
//													+ "News Text: " + fmmNew.Text + "\n" 
//													+ "News Description: " + fmmNew.Description + "\n" 
//													+ "News Link: " + fmmNew.Link + "\n" );

                                        result.News.add(fmmNew);
                                    } catch (Exception ex) {
//											Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.parseXML new, err: ", ex);
                                    }
                                }
                            }
                        }

                        return result;

                    } catch (Exception ex) {
//								Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.parseXML, err: ", ex);
                    }
                }
            } catch (Exception ex) {
//						Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.getStatusFromWeb, err: ", ex);
            }
        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.doInBackground, err: ", ex);
        }

        return null;
    }

    protected void onPostExecute(FmmNewsTaskResult result) {
        try {
            if (result == null) {
                _mHandler.sendEmptyMessage(-1);
                return;
            }

            System.gc();
//				Log.i(Consts.LOG_TAG, "GetFmmNewsTask.onPostExecute");

            LastResult = result;

            _mHandler.sendEmptyMessage(0);

        } catch (Exception ex) {
//				Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.onPostExecute, err: ", ex);
        }
    }

    private String getStatusFromWeb() {
        String result = "";
        HttpClient httpClient = new DefaultHttpClient();

        HttpContext localContext = new BasicHttpContext();

        HttpGet httpGet = new HttpGet(FmmUrl);
        httpGet.setHeader("Content-type", "text/html; charset=utf-8");

        try {
            HttpResponse response = httpClient.execute(httpGet,
                    localContext);
            HttpEntity entity = response.getEntity();
            if (entity != null) {
                String resS = EntityUtils.toString(entity, HTTP.UTF_8);
                String tagOpen = "<div style=\"white-space:nowrap; \" id=\"jahl-wapper-items-jalh-modid196\">";
                String tagClose = "<!-- //HEADLINE CONTENT -->\r\n\t\t</div>";
                if (resS.contains(tagOpen)) {
                    int start = resS.indexOf(tagOpen);
                    int end = resS.indexOf(tagClose) + tagClose.length();
                    result = resS.substring(start, end);
                }

                try {
                    // Try get new urls from fmm
                    final int startIdx = resS.indexOf("<!--{");
                    final int endIdx = resS.indexOf("}-->");
                    if ((startIdx > -1) && (endIdx > -1)) {
                        String configParamsS = resS.substring(startIdx + 5, endIdx);
                        String[] configParams = configParamsS.replace("'", "").split(",");

                        for (String param : configParams) {
                            String[] pArr = param.split(":");

                            switch (pArr[0]) {
                                case "ParteDeAccidente":
                                    ParteDeAccidente = pArr[1] + ":" + pArr[2];
                                    break;
                                case "Formacion":
                                    Formacion = pArr[1] + ":" + pArr[2];
                                    break;
                                case "Altitud":
                                    Altitud = pArr[1] + ":" + pArr[2];
                                    break;
                                case "Facebook":
                                    Facebook = pArr[1] + ":" + pArr[2];
                                    break;
                                case "Twitter":
                                    Twitter = pArr[1] + ":" + pArr[2];
                                    break;
                            }
                        }

                    }

                } catch (Exception ex) {
                    //Log.e(Consts.LOG_TAG, "Error on GetFmmNewsTask.parseXML, err: ", ex);
                }
            }
        } catch (ClientProtocolException e) {
//				Log.e(Consts.LOG_TAG,"Error on getStatusFromWeb.ClientProtocolException, err: ", e);
        } catch (IOException e) {
//				Log.e(Consts.LOG_TAG,"Error on getStatusFromWeb.IOException, err: ", e);
        }

        return result;
    }
}