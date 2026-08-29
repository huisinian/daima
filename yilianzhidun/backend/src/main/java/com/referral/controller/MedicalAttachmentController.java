package com.referral.controller;
import com.referral.common.Result;
import com.referral.service.MedicalAttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
@RestController @RequestMapping("/api/attachments") @RequiredArgsConstructor
public class MedicalAttachmentController {
 private final MedicalAttachmentService service;
 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Result<?> upload(@RequestParam String ownerType,@RequestParam Long ownerId,@RequestPart("file") MultipartFile file,Authentication auth){return Result.success(service.upload((Long)auth.getPrincipal(),role(auth),ownerType,ownerId,file));}
 @GetMapping public Result<?> list(@RequestParam String ownerType,@RequestParam Long ownerId,Authentication auth){return Result.success(service.list((Long)auth.getPrincipal(),role(auth),ownerType,ownerId));}
 @GetMapping("/{id}/content") public ResponseEntity<byte[]> download(@PathVariable Long id,Authentication auth){MedicalAttachmentService.Download f=service.download((Long)auth.getPrincipal(),role(auth),id);String n=URLEncoder.encode(f.fileName,StandardCharsets.UTF_8).replace("+","%20");return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.contentType)).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename*=UTF-8''"+n).header("X-Content-Type-Options","nosniff").body(f.content);}
 @DeleteMapping("/{id}") public Result<?> delete(@PathVariable Long id,Authentication auth){service.delete((Long)auth.getPrincipal(),role(auth),id);return Result.success("Attachment deleted");}
 private String role(Authentication a){return a.getAuthorities().iterator().next().getAuthority().replace("ROLE_","");}
}
