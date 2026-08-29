package com.referral.rag;
public final class RagDocument {
    private final String id,title,organization,url,content,audience;
    public RagDocument(String id,String title,String organization,String url,String content,String audience){this.id=id;this.title=title;this.organization=organization;this.url=url;this.content=content;this.audience=audience;}
    public String getId(){return id;} public String getTitle(){return title;} public String getOrganization(){return organization;} public String getUrl(){return url;} public String getContent(){return content;} public String getAudience(){return audience;}
}
