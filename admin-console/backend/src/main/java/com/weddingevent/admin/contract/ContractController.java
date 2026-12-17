package com.weddingevent.admin.contract;

import com.weddingevent.admin.contract.ContractService.ContractDto;
import com.weddingevent.admin.contract.ContractService.CreateContractRequest;
import com.weddingevent.admin.contract.ContractService.Document;
import com.weddingevent.admin.contract.ContractShareService.ShareResultDto;
import com.weddingevent.admin.contract.ContractShareService.ShareZaloRequest;
import com.weddingevent.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Contracts (FN-ADM-CONTR-01/02). Everyone can view/export/share; creating and delivering need permissions (CR-22). */
@RestController
@RequestMapping("/api/v1/admin/contracts")
public class ContractController {

    private final ContractService service;
    private final ContractShareService sharing;

    public ContractController(ContractService service, ContractShareService sharing) {
        this.service = service;
        this.sharing = sharing;
    }

    @GetMapping
    public ApiResponse<List<ContractDto>> list() {
        return ApiResponse.ok(service.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTRACT_CREATE')")
    public ApiResponse<ContractDto> create(@Valid @RequestBody CreateContractRequest req) {
        return ApiResponse.ok(service.create(req), "Đã tạo hợp đồng");
    }

    /** "Xác nhận bàn giao" (FN-ADM-CONTR-02, v1.1) */
    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAuthority('CONTRACT_DELIVER')")
    public ApiResponse<ContractDto> deliver(@PathVariable UUID id) {
        return ApiResponse.ok(service.deliver(id), "Đã xác nhận bàn giao");
    }

    /** FN-ADM-CONTR-01 endpoint 3: ZNS with the public contract link, through the studio's Zalo OA */
    @PostMapping("/{id}/share-zalo")
    public ApiResponse<ShareResultDto> shareZalo(@PathVariable UUID id, @Valid @RequestBody(required = false) ShareZaloRequest req) {
        return ApiResponse.ok(sharing.shareZalo(id, req == null ? null : req.phoneNumber()), "Đã gửi hợp đồng qua Zalo");
    }

    /** FN-PUB-CONTR-01 */
    @PostMapping("/{id}/revoke-link")
    @PreAuthorize("hasAuthority('CONTRACT_DELIVER')")
    public ApiResponse<Void> revokeLink(@PathVariable UUID id) {
        sharing.revokeLink(id);
        return ApiResponse.ok(null, "Đã thu hồi link hợp đồng");
    }

    @GetMapping(value = "/{id}/preview-html", produces = MediaType.TEXT_HTML_VALUE)
    public String previewHtml(@PathVariable UUID id) {
        return service.previewHtml(id);
    }

    /** Binary A4 PDF (210 x 297 mm) */
    @GetMapping("/{id}/export-pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable UUID id) {
        Document doc = service.exportPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(doc.fileName()).build().toString())
                .body(doc.content());
    }
}
