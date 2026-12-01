package pe.edu.utp.Paway.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.edu.utp.Paway.security.AccountPrincipal;
import pe.edu.utp.Paway.entity.AccountEntity.Role;
import pe.edu.utp.Paway.model.ShipmentStatus;
import pe.edu.utp.Paway.service.QuoteService;
import pe.edu.utp.Paway.service.ShipmentService;

@ControllerAdvice(basePackageClasses = {PublicController.class, PanelController.class, LegalController.class})
public class ViewData {
    private final QuoteService quotes;
    private final ShipmentService shipments;

    public ViewData(QuoteService quotes, ShipmentService shipments) {
        this.quotes = quotes;
        this.shipments = shipments;
    }

    @ModelAttribute("destinations")
    public List<QuoteService.Destination> destinations() { return quotes.destinations(); }
    @ModelAttribute("categories")
    public List<QuoteService.Category> categories() { return quotes.categories(); }
    @ModelAttribute("agencies")
    public List<String> agencies() { return shipments.agencies(); }
    @ModelAttribute("statuses")
    public ShipmentStatus[] statuses() { return ShipmentStatus.values(); }
    /** "" when anonymous, "admin" for the ADMIN account and "client" for a CLIENT account. */
    @ModelAttribute("profile")
    public String profile(@AuthenticationPrincipal AccountPrincipal account) {
        return account == null ? "" : account.role() == Role.ADMIN ? "admin" : "client";
    }
    @ModelAttribute("profileName")
    public String profileName(@AuthenticationPrincipal AccountPrincipal account) {
        return account == null ? "" : account.displayName();
    }
}
